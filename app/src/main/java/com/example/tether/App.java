package com.example.tether;

import android.app.Application;

public class App extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        // Reset session unlock on cold app start so closing/reopening requires PIN verification
        Prefs.setSessionUnlocked(this, false);
    }
}
