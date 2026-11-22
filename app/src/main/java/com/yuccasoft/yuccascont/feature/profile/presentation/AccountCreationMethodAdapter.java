package com.yuccasoft.yuccascont.feature.profile.presentation;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.yuccasoft.yuccascont.R;

import java.util.List;

public final class AccountCreationMethodAdapter
        extends RecyclerView.Adapter<AccountCreationMethodAdapter.ViewHolder> {
    public interface OnMethodSelected {
        void onMethodSelected(AccountCreationMethod method);
    }

    private final List<AccountCreationMethod> methods = AccountCreationMethod.definitions();
    private final OnMethodSelected onMethodSelected;

    public AccountCreationMethodAdapter(OnMethodSelected onMethodSelected) {
        this.onMethodSelected = onMethodSelected;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_account_creation_method, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AccountCreationMethod method = methods.get(position);
        Context context = holder.itemView.getContext();
        holder.icon.setImageResource(method.getIconResourceId());
        holder.title.setText(method.getTitleResourceId());
        holder.description.setText(method.getDescriptionResourceId());
        holder.itemView.setContentDescription(context.getString(
                R.string.profile_account_creation_method_description,
                context.getString(method.getTitleResourceId())));
        holder.itemView.setOnClickListener(ignored -> onMethodSelected.onMethodSelected(method));
    }

    @Override
    public int getItemCount() {
        return methods.size();
    }

    static final class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView icon;
        final TextView title;
        final TextView description;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.account_creation_method_icon);
            title = itemView.findViewById(R.id.account_creation_method_title);
            description = itemView.findViewById(R.id.account_creation_method_description);
        }
    }
}
