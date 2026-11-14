package com.yuccasoft.yuccascont.feature.security.presentation;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

public final class SecurityViewModelFactory implements ViewModelProvider.Factory {
    private final Context context;

    public SecurityViewModelFactory(Context context) {
        this.context = context.getApplicationContext();
    }

    @NonNull
    @Override
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
        if (modelClass.isAssignableFrom(SecurityViewModel.class)) {
            return modelClass.cast(new SecurityViewModel(context));
        }
        throw new IllegalArgumentException("Unknown ViewModel class");
    }
}