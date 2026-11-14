package com.yuccasoft.yuccascont.feature.explore.ui;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.ConcatAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.yuccasoft.yuccascont.R;
import com.yuccasoft.yuccascont.feature.explore.model.ExploreEvent;
import com.yuccasoft.yuccascont.feature.explore.viewmodel.ExploreUiState;
import com.yuccasoft.yuccascont.feature.explore.viewmodel.ExploreViewModel;

public final class ExploreSheetController {
    private final Activity activity;
    private final View root;
    private final ExploreViewModel viewModel;
    private final View feedContent;
    private final View emptyState;
    private final View errorState;
    private final View loadingState;
    private final FrameLayout detailsContainer;
    private final ExploreEventAdapter adapter;
    private final RecyclerView eventList;
    private View detailsView;
    private EventDetailsSheetController detailsController;
    private boolean showingDetails;

    public ExploreSheetController(Activity activity, View root) {
        this.activity = activity;
        this.root = root;
        viewModel = new ViewModelProvider((androidx.lifecycle.ViewModelStoreOwner) activity)
                .get(ExploreViewModel.class);
        feedContent = root.findViewById(R.id.explore_feed_content);
        emptyState = root.findViewById(R.id.explore_event_empty);
        errorState = root.findViewById(R.id.explore_event_error);
        loadingState = root.findViewById(R.id.explore_event_loading);
        detailsContainer = root.findViewById(R.id.event_details_container);
        eventList = root.findViewById(R.id.explore_feed_content);
        eventList.setLayoutManager(new LinearLayoutManager(activity));
        adapter = new ExploreEventAdapter(this::openEvent);
        eventList.setAdapter(new ConcatAdapter(new ExploreFeedHeaderAdapter(), adapter));
        root.findViewById(R.id.explore_event_retry).setOnClickListener(ignored -> viewModel.load());
        viewModel.getState().observe((LifecycleOwner) activity, this::render);
    }

    public boolean handleBack() {
        if (!showingDetails) {
            return false;
        }
        showingDetails = false;
        detailsContainer.setVisibility(View.GONE);
        feedContent.setVisibility(View.VISIBLE);
        return true;
    }

    public void destroy() {
        viewModel.getState().removeObservers((LifecycleOwner) activity);
        if (detailsController != null) {
            detailsController.destroy();
        }
    }

    private void openEvent(ExploreEvent event) {
        if (detailsView == null) {
            detailsView = LayoutInflater.from(activity)
                    .inflate(R.layout.fragment_event_details, detailsContainer, false);
            detailsContainer.addView(detailsView);
            detailsController = new EventDetailsSheetController(activity, detailsView,
                    this::handleBack);
        }
        detailsController.showEvent(event);
        feedContent.setVisibility(View.GONE);
        detailsContainer.setVisibility(View.VISIBLE);
        showingDetails = true;
    }

    private void render(ExploreUiState state) {
        loadingState.setVisibility(state.loading ? View.VISIBLE : View.GONE);
        errorState.setVisibility(state.error == null ? View.GONE : View.VISIBLE);
        eventList.setVisibility(state.error == null && !state.loading ? View.VISIBLE : View.GONE);
        if (state.error != null) {
            emptyState.setVisibility(View.GONE);
            return;
        }
        if (state.loading) {
            emptyState.setVisibility(View.GONE);
            return;
        }
        adapter.submitList(state.events);
        emptyState.setVisibility(state.events.isEmpty() ? View.VISIBLE : View.GONE);
    }
}