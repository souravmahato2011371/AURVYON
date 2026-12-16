use std::env;
use std::path::{Path, PathBuf};
use std::process::{Child, Command, ExitCode};
use std::thread;
use std::time::{Duration, Instant};

const SOCKET_TIMEOUT: Duration = Duration::from_secs(15);
const SOCKET_POLL: Duration = Duration::from_millis(100);

#[derive(Debug)]
struct SessionEnvironment {
    runtime_dir: PathBuf,
    wayland_display: String,
    compositor: String,
    shell: String,
}

impl SessionEnvironment {
    fn from_environment() -> Result<Self, String> {
        let runtime_dir = env::var_os("XDG_RUNTIME_DIR")
            .map(PathBuf::from)
            .ok_or("XDG_RUNTIME_DIR is not set")?;

        if !runtime_dir.is_absolute() {
            return Err("XDG_RUNTIME_DIR must be an absolute path".into());
        }

        let metadata = std::fs::metadata(&runtime_dir)
            .map_err(|e| format!("cannot access XDG_RUNTIME_DIR: {e}"))?;
        if !metadata.is_dir() {
            return Err("XDG_RUNTIME_DIR is not a directory".into());
        }

        #[cfg(unix)]
        {
            use std::os::unix::fs::MetadataExt;
            if metadata.uid() != unsafe { libc_uid() } {
                return Err("XDG_RUNTIME_DIR must be owned by the current user".into());
            }
            if metadata.mode() & 0o077 != 0 {
                return Err("XDG_RUNTIME_DIR permissions must not grant group/other access".into());
            }
        }

        let wayland_display =
            env::var("WAYLAND_DISPLAY").unwrap_or_else(|_| "wayland-0".to_string());
        if !valid_display_name(&wayland_display) {
            return Err("WAYLAND_DISPLAY must be a socket name, not a path".into());
        }

        Ok(Self {
            runtime_dir,
            wayland_display,
            compositor: env::var("AURVYON_COMPOSITOR")
                .unwrap_or_else(|_| "aurvyon-compositor".into()),
            shell: env::var("AURVYON_SHELL")
                .unwrap_or_else(|_| "aurvyon-shell".into()),
        })
    }

    fn socket_path(&self) -> PathBuf {
        self.runtime_dir.join(&self.wayland_display)
    }
}

#[cfg(unix)]
fn libc_uid() -> u32 {
    // SAFETY: getuid has no preconditions and returns the calling process' real UID.
    unsafe extern "C" {
        fn getuid() -> u32;
    }
    // SAFETY: see declaration above.
    unsafe { getuid() }
}

#[cfg(not(unix))]
fn libc_uid() -> u32 {
    0
}

fn executable_available(program: &str) -> bool {
    let path = Path::new(program);
    if path.components().count() > 1 {
        return path.is_file();
    }

    env::var_os("PATH")
        .into_iter()
        .flat_map(|paths| env::split_paths(&paths))
        .any(|directory| directory.join(program).is_file())
}

fn check_environment(env: &SessionEnvironment) -> Result<(), String> {
    if !executable_available(&env.compositor) {
        return Err(format!(
            "compositor executable '{}' was not found",
            env.compositor
        ));
    }
    if !executable_available(&env.shell) {
        return Err(format!("shell executable '{}' was not found", env.shell));
    }
    Ok(())
}

fn valid_display_name(display: &str) -> bool {
    !display.is_empty() && !display.contains('/')
}

fn wait_for_socket(path: &Path, timeout: Duration, compositor: &mut Child) -> Result<(), String> {
    let start = Instant::now();
    while start.elapsed() < timeout {
        if let Some(status) = compositor
            .try_wait()
            .map_err(|e| format!("cannot inspect compositor process: {e}"))?
        {
            return Err(format!("compositor exited before creating its socket (status: {status})"));
        }
        if path.exists() {
            let metadata = std::fs::symlink_metadata(path)
                .map_err(|e| format!("cannot inspect Wayland socket: {e}"))?;
            #[cfg(unix)]
            use std::os::unix::fs::FileTypeExt;
            if metadata.file_type().is_socket() {
                return Ok(());
            }
            return Err(format!(
                "Wayland display path exists but is not a Unix socket: {}",
                path.display()
            ));
        }
        thread::sleep(SOCKET_POLL);
    }
    Err(format!(
        "compositor did not create its Wayland socket within {} seconds: {}",
        timeout.as_secs(),
        path.display()
    ))
}

fn stop_child(child: &mut Child, label: &str) {
    match child.try_wait() {
        Ok(Some(_)) => {}
        Ok(None) => {
            eprintln!("aurvyon-session: stopping {label}");
            if let Err(error) = child.kill() {
                eprintln!("aurvyon-session: could not stop {label}: {error}");
            }
            if let Err(error) = child.wait() {
                eprintln!("aurvyon-session: could not reap {label}: {error}");
            }
        }
        Err(error) => eprintln!("aurvyon-session: could not inspect {label}: {error}"),
    }
}

fn run_session(env: SessionEnvironment) -> Result<ExitCode, String> {
    let socket = env.socket_path();
    if socket.exists() {
        return Err(format!(
            "refusing to start: Wayland socket path already exists: {}",
            socket.display()
        ));
    }

    eprintln!("aurvyon-session: starting compositor '{}'", env.compositor);
    let mut compositor = Command::new(&env.compositor)
        .env("XDG_RUNTIME_DIR", &env.runtime_dir)
        .env("WAYLAND_DISPLAY", &env.wayland_display)
        .spawn()
        .map_err(|e| format!("failed to start compositor: {e}"))?;

    if let Err(error) = wait_for_socket(&socket, SOCKET_TIMEOUT, &mut compositor) {
        stop_child(&mut compositor, "compositor");
        return Err(error);
    }

    eprintln!("aurvyon-session: compositor ready; starting shell '{}'", env.shell);
    let mut shell = match Command::new(&env.shell)
        .env("XDG_RUNTIME_DIR", &env.runtime_dir)
        .env("WAYLAND_DISPLAY", &env.wayland_display)
        .spawn()
    {
        Ok(child) => child,
        Err(error) => {
            stop_child(&mut compositor, "compositor");
            return Err(format!("failed to start shell: {error}"));
        }
    };

    let shell_status = loop {
        if let Some(status) = shell
            .try_wait()
            .map_err(|e| format!("failed while inspecting shell: {e}"))?
        {
            break status;
        }
        if let Some(status) = compositor
            .try_wait()
            .map_err(|e| format!("failed while inspecting compositor: {e}"))?
        {
            stop_child(&mut shell, "shell");
            return Err(format!("compositor exited while the shell was running (status: {status})"));
        }
        thread::sleep(SOCKET_POLL);
    };
    stop_child(&mut compositor, "compositor");

    if shell_status.success() {
        Ok(ExitCode::SUCCESS)
    } else {
        Ok(ExitCode::from(shell_status.code().unwrap_or(1).clamp(1, 255) as u8))
    }
}

fn main() -> ExitCode {
    let args: Vec<String> = env::args().skip(1).collect();
    if args.iter().any(|arg| arg == "--version") {
        println!("aurvyon-session {}", env!("CARGO_PKG_VERSION"));
        return ExitCode::SUCCESS;
    }

    let session = match SessionEnvironment::from_environment() {
        Ok(value) => value,
        Err(error) => {
            eprintln!("aurvyon-session: {error}");
            return ExitCode::FAILURE;
        }
    };

    if args.iter().any(|arg| arg == "--check") {
        return match check_environment(&session) {
            Ok(()) => {
                println!("AURVYON session environment is valid.");
                ExitCode::SUCCESS
            }
            Err(error) => {
                eprintln!("aurvyon-session: {error}");
                ExitCode::FAILURE
            }
        };
    }

    if args.iter().any(|arg| arg == "--help" || arg == "-h") {
        println!("Usage: aurvyon-session [--check|--version|--help]");
        return ExitCode::SUCCESS;
    }

    if let Err(error) = check_environment(&session) {
        eprintln!("aurvyon-session: {error}");
        return ExitCode::FAILURE;
    }

    match run_session(session) {
        Ok(code) => code,
        Err(error) => {
            eprintln!("aurvyon-session: {error}");
            ExitCode::FAILURE
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn display_socket_is_under_runtime_directory() {
        let session = SessionEnvironment {
            runtime_dir: PathBuf::from("/run/user/1000"),
            wayland_display: "wayland-0".into(),
            compositor: "aurvyon-compositor".into(),
            shell: "aurvyon-shell".into(),
        };
        assert_eq!(
            session.socket_path(),
            PathBuf::from("/run/user/1000/wayland-0")
        );
    }

    #[test]
    fn display_name_rejects_paths() {
        assert!(!valid_display_name("../outside"));
        assert!(!valid_display_name(""));
        assert!(valid_display_name("wayland-0"));
    }
}
