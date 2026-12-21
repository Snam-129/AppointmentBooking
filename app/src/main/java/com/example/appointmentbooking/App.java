package com.example.appointmentbooking;

import android.app.Application;

import com.example.appointmentbooking.util.ThemeHelper;

public class App extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        ThemeHelper.apply(this);
    }
}
