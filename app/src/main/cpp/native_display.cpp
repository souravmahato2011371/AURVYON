#include <android/native_window.h>
#include <android/native_window_jni.h>
#include <EGL/egl.h>
#include <GLES2/gl2.h>
#include <jni.h>
#include <atomic>
#include <chrono>
#include <mutex>
#include <thread>

namespace {
std::mutex g_mutex;
std::thread g_thread;
std::atomic<bool> g_running{false};
ANativeWindow* g_window = nullptr;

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
    while (g_running.load()) {
        const auto now = std::chrono::steady_clock::now().time_since_epoch();
        const float phase = static_cast<float>(
            std::chrono::duration_cast<std::chrono::milliseconds>(now).count() % 6000
        ) / 6000.0f;
        glViewport(0, 0, ANativeWindow_getWidth(window), ANativeWindow_getHeight(window));
        glClearColor(0.035f + phase * 0.018f, 0.045f, 0.075f + phase * 0.025f, 1.0f);
        glClear(GL_COLOR_BUFFER_BIT);
        if (!eglSwapBuffers(display, surface)) break;
        std::this_thread::sleep_for(std::chrono::milliseconds(16));
    }
    eglMakeCurrent(display, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT);
    eglDestroySurface(display, surface);
    eglDestroyContext(display, context);
    eglTerminate(display);
}
void stopRenderer() {
    g_running.store(false);
    if (g_thread.joinable()) g_thread.join();
    if (g_window) { ANativeWindow_release(g_window); g_window = nullptr; }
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
Java_com_aurvyon_os_runtime_DirectDisplaySurfaceView_nativeStop(JNIEnv*, jobject) {
    std::lock_guard<std::mutex> lock(g_mutex);
    stopRenderer();
}
