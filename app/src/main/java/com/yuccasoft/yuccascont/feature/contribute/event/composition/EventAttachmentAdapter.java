package com.yuccasoft.yuccascont.feature.contribute.event.composition;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.yuccasoft.yuccascont.R;
import com.yuccasoft.yuccascont.feature.contribute.event.model.EventAttachment;

import java.util.ArrayList;
import java.util.List;

public final class EventAttachmentAdapter
        extends RecyclerView.Adapter<EventAttachmentAdapter.AttachmentViewHolder> {
    public interface Listener {
        void onRemove(EventAttachment attachment);
    }

    private final Listener listener;
    private final List<EventAttachment> attachments = new ArrayList<>();

    public EventAttachmentAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submitList(List<EventAttachment> newAttachments) {
        attachments.clear();
        if (newAttachments != null) {
            attachments.addAll(newAttachments);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AttachmentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_event_attachment, parent, false);
        return new AttachmentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AttachmentViewHolder holder, int position) {
        EventAttachment attachment = attachments.get(position);
        holder.name.setText(attachment.getFileName());
        holder.type.setText(attachment.getMimeType());
        holder.remove.setContentDescription(holder.itemView.getResources().getString(
                R.string.event_remove_named_attachment, attachment.getFileName()));
        holder.remove.setOnClickListener(ignored -> listener.onRemove(attachment));
    }

    @Override
    public int getItemCount() {
        return attachments.size();
    }

    public static final class AttachmentViewHolder extends RecyclerView.ViewHolder {
        private final TextView name;
        private final TextView type;
        private final ImageButton remove;

        private AttachmentViewHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.event_attachment_name);
            type = itemView.findViewById(R.id.event_attachment_type);
            remove = itemView.findViewById(R.id.event_attachment_remove);
        }
    }
}