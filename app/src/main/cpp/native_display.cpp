#include <android/native_window.h>
#include <android/native_window_jni.h>
#include <EGL/egl.h>
#include <GLES2/gl2.h>
#include <jni.h>
#include <algorithm>
#include <atomic>
#include <chrono>
#include <cstdint>
#include <mutex>
#include <thread>
#include <vector>

namespace {
std::mutex g_mutex;
std::mutex g_frame_mutex;
std::thread g_thread;
std::atomic<bool> g_running{false};
ANativeWindow* g_window = nullptr;
std::vector<std::uint8_t> g_pending_frame;
int g_frame_width = 0;
int g_frame_height = 0;
bool g_frame_pending = false;

const char* kVertexShader =
    "attribute vec2 aPosition; attribute vec2 aTexCoord; varying vec2 vTexCoord;"
    "void main(){ gl_Position=vec4(aPosition,0.0,1.0); vTexCoord=aTexCoord; }";
const char* kFragmentShader =
    "precision mediump float; varying vec2 vTexCoord; uniform sampler2D uTexture;"
    "void main(){ gl_FragColor=texture2D(uTexture,vTexCoord); }";

GLuint compileShader(GLenum type, const char* source) {
    GLuint shader = glCreateShader(type);
    glShaderSource(shader, 1, &source, nullptr);
    glCompileShader(shader);
    GLint compiled = GL_FALSE;
    glGetShaderiv(shader, GL_COMPILE_STATUS, &compiled);
    if (compiled != GL_TRUE) {
        glDeleteShader(shader);
        return 0;
    }
    return shader;
}

void renderLoop(ANativeWindow* window) {
    EGLDisplay display = eglGetDisplay(EGL_DEFAULT_DISPLAY);
    if (display == EGL_NO_DISPLAY || !eglInitialize(display, nullptr, nullptr)) return;
    const EGLint configAttributes[] = {
        EGL_RENDERABLE_TYPE, EGL_OPENGL_ES2_BIT, EGL_SURFACE_TYPE, EGL_WINDOW_BIT,
        EGL_RED_SIZE, 8, EGL_GREEN_SIZE, 8, EGL_BLUE_SIZE, 8, EGL_ALPHA_SIZE, 8, EGL_NONE
    };
    EGLConfig config{};
    EGLint configCount = 0;
    if (!eglChooseConfig(display, configAttributes, &config, 1, &configCount) || configCount < 1) {
        eglTerminate(display);
        return;
    }
    const EGLint contextAttributes[] = {EGL_CONTEXT_CLIENT_VERSION, 2, EGL_NONE};
    EGLContext context = eglCreateContext(display, config, EGL_NO_CONTEXT, contextAttributes);
    EGLSurface surface = eglCreateWindowSurface(display, config, window, nullptr);
    if (context == EGL_NO_CONTEXT || surface == EGL_NO_SURFACE ||
        !eglMakeCurrent(display, surface, surface, context)) {
        if (surface != EGL_NO_SURFACE) eglDestroySurface(display, surface);
        if (context != EGL_NO_CONTEXT) eglDestroyContext(display, context);
        eglTerminate(display);
        return;
    }

    GLuint vertex = compileShader(GL_VERTEX_SHADER, kVertexShader);
    GLuint fragment = compileShader(GL_FRAGMENT_SHADER, kFragmentShader);
    GLuint program = 0;
    if (vertex && fragment) {
        program = glCreateProgram();
        glAttachShader(program, vertex);
        glAttachShader(program, fragment);
        glBindAttribLocation(program, 0, "aPosition");
        glBindAttribLocation(program, 1, "aTexCoord");
        glLinkProgram(program);
        GLint linked = GL_FALSE;
        glGetProgramiv(program, GL_LINK_STATUS, &linked);
        if (linked != GL_TRUE) {
            glDeleteProgram(program);
            program = 0;
        }
    }
    if (vertex) glDeleteShader(vertex);
    if (fragment) glDeleteShader(fragment);

    GLuint texture = 0;
    glGenTextures(1, &texture);
    glBindTexture(GL_TEXTURE_2D, texture);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);

    const GLfloat vertices[] = {
        -1.f, -1.f, 0.f, 1.f,
         1.f, -1.f, 1.f, 1.f,
        -1.f,  1.f, 0.f, 0.f,
         1.f,  1.f, 1.f, 0.f
    };
    int texture_width = 0;
    int texture_height = 0;
    while (g_running.load()) {
        std::vector<std::uint8_t> frame;
        int width = 0;
        int height = 0;
        {
            std::lock_guard<std::mutex> lock(g_frame_mutex);
            if (g_frame_pending) {
                frame.swap(g_pending_frame);
                width = g_frame_width;
                height = g_frame_height;
                g_frame_pending = false;
            }
        }

        // The display is a framebuffer viewer: redraw only when a new frame
        // arrives instead of clearing, drawing and swapping at 60 Hz while idle.
        if (frame.empty() || width <= 0 || height <= 0) {
            std::this_thread::sleep_for(std::chrono::milliseconds(2));
            continue;
        }

        glBindTexture(GL_TEXTURE_2D, texture);
        glPixelStorei(GL_UNPACK_ALIGNMENT, 1);
        if (width != texture_width || height != texture_height) {
            // Allocate texture storage only when the desktop resolution changes.
            glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, width, height, 0,
                         GL_RGBA, GL_UNSIGNED_BYTE, nullptr);
            texture_width = width;
            texture_height = height;
        }
        // Update existing GPU storage; glTexImage2D per frame reallocates it.
        glTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, width, height,
                        GL_RGBA, GL_UNSIGNED_BYTE, frame.data());

        glViewport(0, 0, ANativeWindow_getWidth(window), ANativeWindow_getHeight(window));
        glClearColor(0.035f, 0.045f, 0.075f, 1.f);
        glClear(GL_COLOR_BUFFER_BIT);
        if (program) {
            glUseProgram(program);
            glBindTexture(GL_TEXTURE_2D, texture);
            glEnableVertexAttribArray(0);
            glEnableVertexAttribArray(1);
            glVertexAttribPointer(0, 2, GL_FLOAT, GL_FALSE, 4 * sizeof(GLfloat), vertices);
            glVertexAttribPointer(1, 2, GL_FLOAT, GL_FALSE, 4 * sizeof(GLfloat), vertices + 2);
            glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
            glDisableVertexAttribArray(0);
            glDisableVertexAttribArray(1);
        }
        if (!eglSwapBuffers(display, surface)) break;
    }

    glDeleteTextures(1, &texture);
    if (program) glDeleteProgram(program);
    eglMakeCurrent(display, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT);
    eglDestroySurface(display, surface);
    eglDestroyContext(display, context);
    eglTerminate(display);
}

void stopRenderer() {
    g_running.store(false);
    if (g_thread.joinable()) g_thread.join();
    if (g_window) { ANativeWindow_release(g_window); g_window = nullptr; }
    std::lock_guard<std::mutex> frameLock(g_frame_mutex);
    g_pending_frame.clear();
    g_frame_pending = false;
}
}

extern "C" JNIEXPORT void JNICALL
Java_com_aurvyon_os_runtime_DirectDisplaySurfaceView_nativeStart(
    JNIEnv* env, jobject, jobject javaSurface) {
    std::lock_guard<std::mutex> lock(g_mutex);
    stopRenderer();
    g_window = ANativeWindow_fromSurface(env, javaSurface);
    if (!g_window) return;
    g_running.store(true);
    g_thread = std::thread(renderLoop, g_window);
}

extern "C" JNIEXPORT void JNICALL
Java_com_aurvyon_os_runtime_DirectDisplaySurfaceView_nativeSubmitFrame(
    JNIEnv* env, jobject, jobject byteBuffer, jint width, jint height) {
    if (!byteBuffer || width <= 0 || height <= 0) return;
    const jlong capacity = env->GetDirectBufferCapacity(byteBuffer);
    const jlong required = static_cast<jlong>(width) * height * 4;
    if (capacity < required || required <= 0) return;
    auto* bytes = static_cast<std::uint8_t*>(env->GetDirectBufferAddress(byteBuffer));
    if (!bytes) return;
    std::vector<std::uint8_t> copy(bytes, bytes + required);
    std::lock_guard<std::mutex> lock(g_frame_mutex);
    g_pending_frame.swap(copy);
    g_frame_width = width;
    g_frame_height = height;
    g_frame_pending = true;
}

extern "C" JNIEXPORT void JNICALL
Java_com_aurvyon_os_runtime_DirectDisplaySurfaceView_nativeStop(JNIEnv*, jobject) {
    std::lock_guard<std::mutex> lock(g_mutex);
    stopRenderer();
}
