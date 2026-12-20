; SPDX-License-Identifier: GPL-3.0-only
; Copyright (C) 2015-2026 FromTheRags
;
; Installateur Windows (Inno Setup 6.3 ou plus récent).
; Compilé par .github/scripts/package.py, qui fournit AppVersion, QtVersion, SourceDir, OutputDir,
; OutputName et IconFile.

#define AppName "Snake"
#define AppPublisher "FromTheRags"
#define AppURL "https://github.com/FromTheRags/snake-qtjambi"

[Setup]
; Ne jamais changer AppId : il relie les mises à jour à la version déjà installée.
AppId={{9D0B6C52-5E0C-4C0B-9C57-2A1D8E6F4B37}
AppName={#AppName}
AppVersion={#AppVersion}
AppVerName={#AppName} {#AppVersion} (Qt {#QtVersion})
AppPublisher={#AppPublisher}
AppPublisherURL={#AppURL}
AppSupportURL={#AppURL}/issues
AppUpdatesURL={#AppURL}/releases
AppCopyright=Copyright (C) 2015-2026 {#AppPublisher}
VersionInfoVersion={#AppVersion}
; Toujours pour l'utilisateur courant : les droits administrateur ne sont jamais demandés.
PrivilegesRequired=lowest
DefaultDirName={autopf}\{#AppName}
DisableProgramGroupPage=yes
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
; Minimum de Qt 6.12 : Windows 10 1809
MinVersion=10.0.17763
OutputDir={#OutputDir}
OutputBaseFilename={#OutputName}
SetupIconFile={#IconFile}
UninstallDisplayIcon={app}\Snake.exe
WizardStyle=modern
Compression=lzma2/ultra64
SolidCompression=yes

[Languages]
Name: "fr"; MessagesFile: "compiler:Languages\French.isl"
Name: "en"; MessagesFile: "compiler:Default.isl"

[Tasks]
Name: "desktopicon"; Description: "{cm:CreateDesktopIcon}"; GroupDescription: "{cm:AdditionalIcons}"; Flags: unchecked

[InstallDelete]
; Les noms de ces fichiers contiennent la version : on retire ceux de l'ancienne.
Type: files; Name: "{app}\app\snake-qtjambi-*.jar"
Type: files; Name: "{app}\app\lib\qtjambi-*.jar"

[Files]
Source: "{#SourceDir}\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{autoprograms}\{#AppName}"; Filename: "{app}\Snake.exe"; Comment: "{#AppName} {#AppVersion} (Qt {#QtVersion})"
Name: "{autodesktop}\{#AppName}"; Filename: "{app}\Snake.exe"; Comment: "{#AppName} {#AppVersion} (Qt {#QtVersion})"; Tasks: desktopicon

[Run]
Filename: "{app}\Snake.exe"; Description: "{cm:LaunchProgram,{#AppName}}"; Flags: nowait postinstall skipifsilent

; La désinstallation conserve les scores (dossier .snake-qtjambi de l'utilisateur).
