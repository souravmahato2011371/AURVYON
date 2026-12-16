# The root autologin exists only in the disposable live ISO.
# Create a normal unprivileged desktop account and hand the console to it.
if [[ "$(tty 2>/dev/null)" == "/dev/tty1" ]] && ! id aurvyon >/dev/null 2>&1; then
    useradd --create-home --groups wheel --shell /bin/bash aurvyon
    printf '%s\n' 'aurvyon:aurvyon' | chpasswd
    install -d -m 0755 -o aurvyon -g aurvyon /home/aurvyon/.config
    cp -a /etc/skel/.config/. /home/aurvyon/.config/
    chown -R aurvyon:aurvyon /home/aurvyon/.config
fi

if [[ "$(tty 2>/dev/null)" == "/dev/tty1" ]] && id aurvyon >/dev/null 2>&1; then
    exec su - aurvyon
fi
