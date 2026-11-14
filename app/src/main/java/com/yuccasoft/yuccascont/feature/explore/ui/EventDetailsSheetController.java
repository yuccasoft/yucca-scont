package com.yuccasoft.yuccascont.feature.explore.ui;

import android.app.Activity;
import android.content.res.Resources;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.format.DateFormat;
import android.view.View;
import android.widget.TextView;

import androidx.core.widget.NestedScrollView;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.yuccasoft.yuccascont.R;
import com.yuccasoft.yuccascont.feature.contribute.event.composition.EventMessageAdapter;
import com.yuccasoft.yuccascont.feature.explore.model.ExploreEvent;
import com.yuccasoft.yuccascont.feature.explore.viewmodel.EventDetailsUiState;
import com.yuccasoft.yuccascont.feature.explore.viewmodel.EventDetailsViewModel;

import java.util.Date;

final class EventDetailsSheetController {
    private final Activity activity;
    private final View root;
    private final EventDetailsViewModel viewModel;
    private final TextView category;
    private final TextView title;
    private final TextView ranking;
    private final TextView created;
    private final TextView description;
    private final TextView emptyMessages;
    private final android.widget.ImageView image;
    private final NestedScrollView detailsScroll;
    private final TextInputEditText messageInput;
    private final RecyclerView messageList;
    private final EventMessageAdapter messageAdapter = new EventMessageAdapter();
    private ExploreEvent selectedEvent;

    EventDetailsSheetController(Activity activity, View root, Runnable onBack) {
        this.activity = activity;
        this.root = root;
        viewModel = new ViewModelProvider((androidx.lifecycle.ViewModelStoreOwner) activity)
                .get(EventDetailsViewModel.class);
        category = root.findViewById(R.id.event_details_category);
        title = root.findViewById(R.id.event_details_title);
        ranking = root.findViewById(R.id.event_details_ranking);
        created = root.findViewById(R.id.event_details_created);
        description = root.findViewById(R.id.event_details_description);
        image = root.findViewById(R.id.event_details_image);
        detailsScroll = root.findViewById(R.id.event_details_scroll);
        emptyMessages = root.findViewById(R.id.event_details_messages_empty);
        messageInput = root.findViewById(R.id.event_details_message_input);
        messageList = root.findViewById(R.id.event_details_message_list);
        messageList.setLayoutManager(new LinearLayoutManager(activity));
        messageList.setAdapter(messageAdapter);
        messageList.setNestedScrollingEnabled(false);

        root.findViewById(R.id.event_details_back).setOnClickListener(ignored -> onBack.run());
        root.findViewById(R.id.event_details_send_message).setOnClickListener(
                ignored -> sendMessage());
        messageInput.setOnEditorActionListener((textView, actionId, event) -> {
            sendMessage();
            return true;
        });
        viewModel.getState().observe((androidx.lifecycle.LifecycleOwner) activity,
                this::renderMessages);
    }

    void showEvent(ExploreEvent event) {
        selectedEvent = event;
        title.setText(event.getTitle());
        category.setText(categoryTitleResource(event.getEventType()));
        ranking.setText(activity.getString(R.string.explore_event_ranking, event.getRanking()));
        Date createdAt = new Date(event.getCreatedAtEpochMillis());
        String reportTime = DateFormat.getMediumDateFormat(activity).format(createdAt) + " "
            + DateFormat.getTimeFormat(activity).format(createdAt);
        created.setText(activity.getString(R.string.explore_event_created, reportTime));
        description.setText(event.getDescription());
        image.setContentDescription(activity.getString(R.string.explore_event_image_description,
                event.getTitle()));
        try {
            image.setImageResource(event.getImageResourceId() == 0
                    ? R.drawable.map_placeholder_background : event.getImageResourceId());
        } catch (Resources.NotFoundException exception) {
            image.setImageResource(R.drawable.map_placeholder_background);
        }
        viewModel.selectEvent(event);
    }

    void destroy() {
        viewModel.getState().removeObservers((androidx.lifecycle.LifecycleOwner) activity);
    }

    private void sendMessage() {
        Editable editable = messageInput.getText();
        String text = editable == null ? "" : editable.toString();
        if (text.trim().isEmpty()) {
            Snackbar.make(root, R.string.explore_message_empty, Snackbar.LENGTH_SHORT).show();
            return;
        }
        viewModel.addMessage(text);
        messageInput.setText("");
        detailsScroll.post(() -> detailsScroll.fullScroll(View.FOCUS_DOWN));
    }

    private void renderMessages(EventDetailsUiState state) {
        if (selectedEvent == null || state.event == null
                || !selectedEvent.getId().equals(state.event.getId())) {
            return;
        }
        messageAdapter.submitList(state.messages);
        emptyMessages.setVisibility(state.messages.isEmpty() ? View.VISIBLE : View.GONE);
        if (!state.messages.isEmpty()) {
            messageList.post(() -> messageList.scrollToPosition(state.messages.size() - 1));
        }
    }

    private int categoryTitleResource(String eventType) {
        switch (eventType) {
            case "TRAFFIC":
                return R.string.explore_event_type_traffic;
            case "DISCOUNT":
                return R.string.explore_event_type_discount;
            case "INCIDENT":
                return R.string.explore_event_type_incident;
            case "WEATHER":
                return R.string.explore_event_type_weather;
            case "EVENT":
                return R.string.explore_event_type_community;
            default:
                return R.string.explore_event_type_road;
        }
    }
}