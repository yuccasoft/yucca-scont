package com.yuccasoft.yuccascont.feature.profile.presentation;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.yuccasoft.yuccascont.R;
import com.yuccasoft.yuccascont.feature.profile.domain.Account;

import java.util.ArrayList;
import java.util.List;

public final class ProfileAccountAdapter
        extends RecyclerView.Adapter<ProfileAccountAdapter.AccountViewHolder> {
    public interface Listener {
        void onAccountSelected(Account account);
    }

    public interface DetailsListener {
        void onActiveAccountSelected(Account account);
    }

    private final Listener listener;
    private final DetailsListener detailsListener;
    private final List<Account> accounts = new ArrayList<>();
    private String activeAccountId = "";
    private String switchingAccountId;

    public ProfileAccountAdapter(Listener listener, DetailsListener detailsListener) {
        this.listener = listener;
        this.detailsListener = detailsListener;
    }

    public void submit(List<Account> updated, String activeId, String switchingId) {
        accounts.clear();
        accounts.addAll(updated);
        activeAccountId = activeId == null ? "" : activeId;
        switchingAccountId = switchingId;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AccountViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_profile_account, parent, false);
        return new AccountViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AccountViewHolder holder, int position) {
        holder.bind(accounts.get(position));
    }

    @Override
    public int getItemCount() {
        return accounts.size();
    }

    final class AccountViewHolder extends RecyclerView.ViewHolder {
        private final ImageView avatar;
        private final TextView name;
        private final TextView level;
        private final TextView active;
        private final MaterialButton select;

        AccountViewHolder(@NonNull View itemView) {
            super(itemView);
            avatar = itemView.findViewById(R.id.profile_account_avatar);
            name = itemView.findViewById(R.id.profile_account_name);
            level = itemView.findViewById(R.id.profile_account_level);
            active = itemView.findViewById(R.id.profile_account_active);
            select = itemView.findViewById(R.id.profile_account_select);
        }

        void bind(Account account) {
            Context context = itemView.getContext();
            boolean isActive = account.getId().equals(activeAccountId);
            boolean isSwitching = account.getId().equals(switchingAccountId);
            name.setText(account.getName());
            level.setText(context.getString(R.string.profile_account_level_xp,
                    account.getLevel(), account.getLevelName(), account.getXp()));
            avatar.setContentDescription(context.getString(
                    R.string.profile_account_avatar, account.getName()));
            active.setVisibility(isActive ? View.VISIBLE : View.GONE);
            select.setEnabled(!isActive && switchingAccountId == null);
            select.setText(isSwitching ? R.string.profile_switching : R.string.profile_select);
            select.setOnClickListener(ignored -> listener.onAccountSelected(account));
            boolean canOpenDetails = isActive && switchingAccountId == null;
            itemView.setOnClickListener(canOpenDetails
                    ? ignored -> detailsListener.onActiveAccountSelected(account) : null);
            itemView.setClickable(canOpenDetails);
            itemView.setFocusable(canOpenDetails);
            itemView.setContentDescription(canOpenDetails
                    ? context.getString(R.string.profile_open_account_details) : null);
        }
    }
}
