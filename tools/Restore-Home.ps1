param([Parameter(Mandatory)][string]$Device, [string]$AdbPath = 'adb.exe')
$ErrorActionPreference='Stop'
$adb=$AdbPath
$d=$Device
& $adb connect $d
if ((& $adb -s $d shell getprop ro.product.device).Trim() -ne 'pioneer5_sdp_lr') {throw 'Wrong device'}
if ((& $adb -s $d shell getprop ro.build.display.id) -notmatch 'houmk.20250604.190717') {throw 'Unexpected firmware'}
& $adb -s $d shell settings put global nl_curr_home_launcher com.zeasn.whale.saas
if ((& $adb -s $d shell settings get global nl_curr_home_launcher).Trim() -ne 'com.zeasn.whale.saas') {throw 'Launcher restore failed'}
& $adb -s $d shell cmd appops set --user 0 com.zeasn.whale.saas SYSTEM_ALERT_WINDOW default
if ($LASTEXITCODE) {throw 'Failed to restore Zeasn overlay setting'}
& $adb -s $d shell cmd package set-home-activity --user 0 com.newlink.provision/.FallbackHome
& $adb -s $d shell am start -n com.zeasn.whale.saas/com.zeasn.whale.open.launcher.technical.ui.WelComeActivity
Write-Output 'Restart the projector to reload its original launcher setting.'
