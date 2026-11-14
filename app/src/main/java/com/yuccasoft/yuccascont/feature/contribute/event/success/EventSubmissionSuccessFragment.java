package com.yuccasoft.yuccascont.feature.contribute.event.success;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.yuccasoft.yuccascont.MainActivity;
import com.yuccasoft.yuccascont.R;

public final class EventSubmissionSuccessFragment extends Fragment {
    private static final String ARG_EVENT_ID = "event_id";
    private static final String ARG_MOCK_RESULT = "mock_result";

    public EventSubmissionSuccessFragment() {
        super(R.layout.fragment_event_submission_success);
    }

    public static EventSubmissionSuccessFragment newInstance(String eventId, boolean mockResult) {
        EventSubmissionSuccessFragment fragment = new EventSubmissionSuccessFragment();
        Bundle arguments = new Bundle();
        arguments.putString(ARG_EVENT_ID, eventId);
        arguments.putBoolean(ARG_MOCK_RESULT, mockResult);
        fragment.setArguments(arguments);
        return fragment;
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        Bundle arguments = getArguments();
        String eventId = arguments == null ? null : arguments.getString(ARG_EVENT_ID);
        boolean mockResult = arguments != null && arguments.getBoolean(ARG_MOCK_RESULT);
        TextView reference = view.findViewById(R.id.event_success_reference);
        TextView title = view.findViewById(R.id.event_success_title);
        TextView body = view.findViewById(R.id.event_success_body);
        title.setText(mockResult ? R.string.event_mock_success_title : R.string.event_success_title);
        body.setText(mockResult ? R.string.event_mock_success_body : R.string.event_success_body);
        if (eventId != null && !eventId.isEmpty()) {
            reference.setText(getString(R.string.event_success_reference, eventId));
            reference.setVisibility(View.VISIBLE);
        }
        view.findViewById(R.id.event_mock_success_notice)
                .setVisibility(mockResult ? View.VISIBLE : View.GONE);
        view.findViewById(R.id.event_success_back).setOnClickListener(ignored ->
                ((MainActivity) requireActivity()).returnToExploreAfterSubmission());
    }
}