package com.yuccasoft.yuccascont.feature.contribute.event.composition;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.yuccasoft.yuccascont.R;
import com.yuccasoft.yuccascont.feature.contribute.event.model.EventMessage;

import java.util.ArrayList;
import java.util.List;

public final class EventMessageAdapter extends RecyclerView.Adapter<EventMessageAdapter.MessageViewHolder> {
    private final List<EventMessage> messages = new ArrayList<>();

    public void submitList(List<EventMessage> newMessages) {
        messages.clear();
        if (newMessages != null) {
            messages.addAll(newMessages);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MessageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_event_message, parent, false);
        return new MessageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MessageViewHolder holder, int position) {
        holder.message.setText(messages.get(position).getDisplayText());
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    public static final class MessageViewHolder extends RecyclerView.ViewHolder {
        private final TextView message;

        private MessageViewHolder(@NonNull View itemView) {
            super(itemView);
            message = itemView.findViewById(R.id.event_message_text);
        }
    }
}