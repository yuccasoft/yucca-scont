package com.yuccasoft.yuccascont.feature.contribute.event.composition;

import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.yuccasoft.yuccascont.MainActivity;
import com.yuccasoft.yuccascont.R;
import com.yuccasoft.yuccascont.feature.contribute.event.model.EventAttachment;
import com.yuccasoft.yuccascont.feature.contribute.event.model.EventSubmissionResult;

import java.util.ArrayList;
import java.util.List;

public final class EventCompositionFragment extends Fragment {
    private static final String ARG_EVENT_TYPE = "event_type";
    private static final String ARG_EVENT_TITLE = "event_title";

    private ActivityResultLauncher<String[]> attachmentPicker;
    private EventCompositionViewModel viewModel;
    private EventMessageAdapter messageAdapter;
    private EventAttachmentAdapter attachmentAdapter;
    private RecyclerView messageList;
    private RecyclerView attachmentList;
    private TextView emptyState;
    private View errorView;
    private TextView errorText;
    private TextView titleView;
    private TextInputEditText messageInput;
    private FloatingActionButton sendButton;
    private ProgressBar sendProgress;
    private View addMessageButton;
    private View addAttachmentButton;
    private boolean navigatingToSuccess;

    public EventCompositionFragment() {
        super(R.layout.fragment_event_composition);
    }

    public static EventCompositionFragment newInstance(String eventType, String eventTitle) {
        EventCompositionFragment fragment = new EventCompositionFragment();
        Bundle arguments = new Bundle();
        arguments.putString(ARG_EVENT_TYPE, eventType);
        arguments.putString(ARG_EVENT_TITLE, eventTitle);
        fragment.setArguments(arguments);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        attachmentPicker = registerForActivityResult(
                new ActivityResultContracts.OpenMultipleDocuments(), this::onDocumentsPicked);
        requireActivity().getOnBackPressedDispatcher().addCallback(this,
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        onBackRequested();
                    }
                });
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        String eventType = getArguments() == null ? null : getArguments().getString(ARG_EVENT_TYPE);
        String eventTitle = getArguments() == null ? null : getArguments().getString(ARG_EVENT_TITLE);
        viewModel = new ViewModelProvider(this).get(EventCompositionViewModel.class);
        viewModel.setEventType(eventType, eventTitle);

        titleView = view.findViewById(R.id.composition_event_title);
        messageInput = view.findViewById(R.id.event_message_input);
        sendButton = view.findViewById(R.id.event_send_button);
        sendProgress = view.findViewById(R.id.event_send_progress);
        errorView = view.findViewById(R.id.event_submission_error);
        errorText = view.findViewById(R.id.event_submission_error_text);
        emptyState = view.findViewById(R.id.event_message_empty);
        messageList = view.findViewById(R.id.event_message_list);
        attachmentList = view.findViewById(R.id.event_attachment_list);
        addMessageButton = view.findViewById(R.id.event_add_message);
        addAttachmentButton = view.findViewById(R.id.event_add_attachment);

        titleView.setText(eventTitle == null || eventTitle.trim().isEmpty()
                ? getString(R.string.event_unknown_type) : eventTitle);
        messageAdapter = new EventMessageAdapter();
        messageList.setLayoutManager(new LinearLayoutManager(requireContext()));
        messageList.setAdapter(messageAdapter);

        attachmentAdapter = new EventAttachmentAdapter(this::removeAttachment);
        attachmentList.setLayoutManager(new LinearLayoutManager(requireContext(),
                LinearLayoutManager.HORIZONTAL, false));
        attachmentList.setAdapter(attachmentAdapter);

        messageInput.setText(viewModel.getDraftText());
        messageInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence value, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence value, int start, int before, int count) {
                viewModel.setDraftText(value == null ? "" : value.toString());
            }

            @Override
            public void afterTextChanged(Editable value) {
            }
        });
        view.findViewById(R.id.composition_back).setOnClickListener(ignored -> onBackRequested());
        addMessageButton.setOnClickListener(ignored -> addCurrentMessage());
        addAttachmentButton.setOnClickListener(ignored -> attachmentPicker.launch(
                new String[] {"*/*"}));
        sendButton.setOnClickListener(ignored -> {
            addCurrentMessage();
            viewModel.submit();
        });
        view.findViewById(R.id.event_submission_retry).setOnClickListener(
            ignored -> viewModel.submit());

        viewModel.getState().observe(getViewLifecycleOwner(), this::render);
    }

    public void onBackRequested() {
        if (viewModel != null && viewModel.isSubmitting()) {
            Snackbar.make(requireView(), R.string.event_submission_in_progress,
                    Snackbar.LENGTH_SHORT).show();
            return;
        }
        if (viewModel != null && viewModel.hasUnsavedContent()) {
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.event_discard_title)
                    .setMessage(R.string.event_discard_message)
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(R.string.event_discard_action,
                            (dialog, which) -> ((MainActivity) requireActivity())
                                    .returnToContribute())
                    .show();
            return;
        }
        ((MainActivity) requireActivity()).returnToContribute();
    }

    private void addCurrentMessage() {
        Editable value = messageInput.getText();
        String text = value == null ? "" : value.toString();
        if (text.trim().isEmpty()) {
            return;
        }
        viewModel.addMessage(text);
        messageInput.setText("");
    }

    private void onDocumentsPicked(List<Uri> uris) {
        if (uris == null || uris.isEmpty()) {
            return;
        }
        List<EventAttachment> picked = new ArrayList<>();
        for (Uri uri : uris) {
            try {
                requireContext().getContentResolver().takePersistableUriPermission(uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (SecurityException | UnsupportedOperationException ignored) {
            }
            EventAttachment attachment = readAttachment(uri);
            if (attachment != null) {
                picked.add(attachment);
            }
        }
        viewModel.addAttachments(picked);
    }

    private EventAttachment readAttachment(Uri uri) {
        try (ParcelFileDescriptor descriptor = requireContext().getContentResolver()
                .openFileDescriptor(uri, "r")) {
            if (descriptor == null) {
                showAttachmentError();
                return null;
            }
        } catch (Exception exception) {
            showAttachmentError();
            return null;
        }
        String fileName = getString(R.string.event_attachment_unknown_name);
        long size = -1;
        try (Cursor cursor = requireContext().getContentResolver().query(uri,
                new String[] {OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE},
                null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int nameColumn = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (nameColumn >= 0 && !cursor.isNull(nameColumn)) {
                    fileName = cursor.getString(nameColumn);
                }
                int sizeColumn = cursor.getColumnIndex(OpenableColumns.SIZE);
                if (sizeColumn >= 0 && !cursor.isNull(sizeColumn)) {
                    size = cursor.getLong(sizeColumn);
                }
            }
        } catch (RuntimeException ignored) {
        }
        String mimeType = requireContext().getContentResolver().getType(uri);
        if (mimeType == null || mimeType.trim().isEmpty()) {
            mimeType = "application/octet-stream";
        }
        return EventAttachment.pending(uri.toString(), fileName, mimeType, size);
    }

    private void showAttachmentError() {
        Snackbar.make(requireView(), R.string.event_attachment_inaccessible,
                Snackbar.LENGTH_LONG).show();
    }

    private void removeAttachment(EventAttachment attachment) {
        EventAttachment removed = viewModel.removeAttachment(attachment.getId());
        if (removed != null) {
            try {
                requireContext().getContentResolver().releasePersistableUriPermission(
                        Uri.parse(removed.getContentUri()), Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (SecurityException | UnsupportedOperationException ignored) {
            }
        }
    }

    private void render(EventCompositionUiState state) {
        titleView.setText(state.eventTitle == null || state.eventTitle.trim().isEmpty()
                ? getString(R.string.event_unknown_type) : state.eventTitle);
        messageAdapter.submitList(state.messages);
        emptyState.setVisibility(state.messages.isEmpty() ? View.VISIBLE : View.GONE);
        if (!state.messages.isEmpty()) {
            messageList.scrollToPosition(state.messages.size() - 1);
        }
        attachmentAdapter.submitList(state.attachments);
        attachmentList.setVisibility(state.attachments.isEmpty() ? View.GONE : View.VISIBLE);

        sendButton.setEnabled(!state.submitting);
        sendButton.setVisibility(state.submitting ? View.GONE : View.VISIBLE);
        sendProgress.setVisibility(state.submitting ? View.VISIBLE : View.GONE);
        addMessageButton.setEnabled(!state.submitting);
        addAttachmentButton.setEnabled(!state.submitting);
        messageInput.setEnabled(!state.submitting);
        errorView.setVisibility(state.result != null && !state.result.isSuccessful()
                ? View.VISIBLE : View.GONE);
        if (state.result != null && !state.result.isSuccessful()) {
            int message = state.result.getErrorCode() == EventSubmissionResult.ErrorCode.VALIDATION
                    ? R.string.event_submission_empty : R.string.event_submission_failed;
            errorText.setText(message);
        }
        if (state.result != null && state.result.isSuccessful() && !navigatingToSuccess) {
            navigatingToSuccess = true;
            viewModel.consumeResult();
            ((MainActivity) requireActivity()).showEventSubmissionSuccess(state.result);
        }
    }
}