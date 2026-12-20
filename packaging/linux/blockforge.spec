Name:           blockforge
Version:        1.0.0
Release:        1%{?dist}
Summary:        Native Linux Minecraft Java, Modded, Proxy, and Bedrock Server Manager
License:        GPL-3.0-or-later
URL:            https://github.com/greygrudge/BlockForge
AutoReqProv:    no
%define _binary_payload w7.xzdio

%description
BlockForge is a free and open-source Minecraft server manager for Linux and Android.
It supports Paper, Purpur, Folia, Fabric, NeoForge, Forge, Vanilla, Velocity, BungeeCord,
and Bedrock servers with automatic portable OpenJDK provisioning, built-in Bore/Playit/UPnP
networking, an adaptive Compose Desktop GUI, and a Web-Only remote admin daemon mode.

%pre
getent group blockforge >/dev/null || groupadd -r blockforge
getent passwd blockforge >/dev/null || useradd -r -g blockforge -d /var/lib/blockforge -s /sbin/nologin blockforge

%install
mkdir -p %{buildroot}/opt/blockforge
cp -a %{_sourcedir}/blockforge-dist/* %{buildroot}/opt/blockforge/
chmod 755 %{buildroot}/opt/blockforge/bin/blockforge
mkdir -p %{buildroot}/usr/bin
ln -sf /opt/blockforge/bin/blockforge %{buildroot}/usr/bin/blockforge
install -Dm644 %{_sourcedir}/blockforge.desktop %{buildroot}/usr/share/applications/blockforge.desktop
install -Dm644 %{_sourcedir}/blockforge.png %{buildroot}/usr/share/icons/hicolor/512x512/apps/blockforge.png
install -Dm644 %{_sourcedir}/blockforge.png %{buildroot}/usr/share/pixmaps/blockforge.png
install -Dm644 %{_sourcedir}/blockforge.service %{buildroot}/usr/lib/systemd/system/blockforge.service
install -Dm644 %{_sourcedir}/blockforge.sysusers %{buildroot}/usr/lib/sysusers.d/blockforge.conf

%files
/opt/blockforge
/usr/bin/blockforge
/usr/share/applications/blockforge.desktop
/usr/share/icons/hicolor/512x512/apps/blockforge.png
/usr/share/pixmaps/blockforge.png
/usr/lib/systemd/system/blockforge.service
/usr/lib/sysusers.d/blockforge.conf
