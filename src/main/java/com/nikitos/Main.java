package com.nikitos;


import com.nikitos.platform.DesktopLauncher;
import com.nikitos.platformBridge.LauncherParams;


public class Main {
    public static void main(String[] args) {
        LauncherParams launcherParams = new LauncherParams()
                .setFullScreen(false)
                .setDebug(true)
                .setUseBSOD(false)
                .setStartPage(unused -> new MainRenderer());
        DesktopLauncher desktopLauncher = new DesktopLauncher(launcherParams);
        desktopLauncher.run();
    }
}