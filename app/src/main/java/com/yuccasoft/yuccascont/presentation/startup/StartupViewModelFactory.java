package com.yuccasoft.yuccascont.presentation.startup;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

public final class StartupViewModelFactory implements ViewModelProvider.Factory {
    private final Context context;

    public StartupViewModelFactory(Context context) {
        this.context = context.getApplicationContext();
    }

    @NonNull
    @Override
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
        if (modelClass.isAssignableFrom(StartupViewModel.class)) {
            return modelClass.cast(new StartupViewModel(context));
        }
        throw new IllegalArgumentException("Unknown ViewModel class");
    }
}