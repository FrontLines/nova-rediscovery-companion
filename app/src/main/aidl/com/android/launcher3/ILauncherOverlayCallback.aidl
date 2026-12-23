package com.android.launcher3;

interface ILauncherOverlayCallback {
    oneway void overlayScrollChanged(float progress);
    oneway void overlayStatusChanged(int status);
}
