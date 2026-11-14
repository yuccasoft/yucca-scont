package com.yuccasoft.yuccascont.feature.explore.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.content.res.Resources;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.yuccasoft.yuccascont.R;
import com.yuccasoft.yuccascont.feature.explore.model.ExploreEvent;

public final class ExploreEventAdapter
        extends ListAdapter<ExploreEvent, ExploreEventAdapter.EventViewHolder> {
    public interface Listener {
        void onEventSelected(ExploreEvent event);
    }

    private final Listener listener;

    public ExploreEventAdapter(Listener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    @NonNull
    @Override
    public EventViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_explore_event, parent, false);
        return new EventViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EventViewHolder holder, int position) {
        ExploreEvent event = getItem(position);
        holder.title.setText(event.getTitle());
        holder.description.setText(event.getDescription());
        holder.ranking.setText(holder.itemView.getResources().getString(
                R.string.explore_event_ranking, event.getRanking()));
        holder.ranking.setContentDescription(holder.itemView.getResources().getString(
                R.string.explore_event_ranking_description, event.getRanking()));
        holder.category.setText(categoryTitleResource(event.getEventType()));
        holder.image.setContentDescription(holder.itemView.getResources().getString(
                R.string.explore_event_image_description, event.getTitle()));
        try {
            holder.image.setImageResource(event.getImageResourceId() == 0
                    ? R.drawable.map_placeholder_background : event.getImageResourceId());
        } catch (Resources.NotFoundException exception) {
            holder.image.setImageResource(R.drawable.map_placeholder_background);
        }
        holder.itemView.setContentDescription(event.getTitle());
        holder.itemView.setTag(event.getId());
        holder.itemView.setOnClickListener(ignored -> listener.onEventSelected(event));
    }

    private static int categoryTitleResource(String eventType) {
        if ("TRAFFIC".equals(eventType)) {
            return R.string.explore_event_type_traffic;
        }
        if ("DISCOUNT".equals(eventType)) {
            return R.string.explore_event_type_discount;
        }
        if ("INCIDENT".equals(eventType)) {
            return R.string.explore_event_type_incident;
        }
        if ("WEATHER".equals(eventType)) {
            return R.string.explore_event_type_weather;
        }
        if ("EVENT".equals(eventType)) {
            return R.string.explore_event_type_community;
        }
        return R.string.explore_event_type_road;
    }

    private static final DiffUtil.ItemCallback<ExploreEvent> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<ExploreEvent>() {
                @Override
                public boolean areItemsTheSame(@NonNull ExploreEvent oldItem,
                                               @NonNull ExploreEvent newItem) {
                    return oldItem.getId().equals(newItem.getId());
                }

                @Override
                public boolean areContentsTheSame(@NonNull ExploreEvent oldItem,
                                                  @NonNull ExploreEvent newItem) {
                    return oldItem.getEventType().equals(newItem.getEventType())
                            && oldItem.getTitle().equals(newItem.getTitle())
                            && oldItem.getDescription().equals(newItem.getDescription())
                            && oldItem.getStatus() == newItem.getStatus()
                            && java.util.Objects.equals(oldItem.getImageUrl(), newItem.getImageUrl())
                            && oldItem.getImageResourceId() == newItem.getImageResourceId()
                            && Double.compare(oldItem.getRanking(), newItem.getRanking()) == 0
                            && oldItem.getCreatedAtEpochMillis() == newItem.getCreatedAtEpochMillis();
                }
            };

    static final class EventViewHolder extends RecyclerView.ViewHolder {
        private final ImageView image;
        private final TextView title;
        private final TextView ranking;
        private final TextView category;
        private final TextView description;

        EventViewHolder(@NonNull View itemView) {
            super(itemView);
            image = itemView.findViewById(R.id.explore_event_image);
            title = itemView.findViewById(R.id.explore_event_title);
            ranking = itemView.findViewById(R.id.explore_event_ranking);
            category = itemView.findViewById(R.id.explore_event_category);
            description = itemView.findViewById(R.id.explore_event_description);
        }
    }
}