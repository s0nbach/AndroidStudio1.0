package com.example.androidstudio10.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.androidstudio10.MainActivity;
import com.example.androidstudio10.R;
import com.example.androidstudio10.data.model.Reader;
import com.example.androidstudio10.domain.service.ReaderService;
import com.example.androidstudio10.domain.service.ValidationException;
import com.example.androidstudio10.ui.LibraryAppContainer;
import com.example.androidstudio10.ui.adapter.ReaderAdapter;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.List;
import java.util.Map;

/**
 * MH-04: Màn hình Cấp thẻ và Xem danh sách Độc giả (FR-04, BR-08, LG-01, LG-02).
 */
public class ReaderListFragment extends Fragment {

    private ReaderService readerService;
    private ReaderAdapter adapter;

    private TextInputLayout tilName;
    private TextInputLayout tilEmail;
    private TextInputLayout tilPhone;
    private TextInputEditText etName;
    private TextInputEditText etEmail;
    private TextInputEditText etPhone;
    private CheckBox cbConsent;
    private TextView tvConsentError;
    private TextView tvEmpty;
    private RecyclerView rvReaders;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_reader_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        readerService = LibraryAppContainer.getInstance(requireContext()).getReaderService();

        tilName = view.findViewById(R.id.til_reader_name);
        tilEmail = view.findViewById(R.id.til_reader_email);
        tilPhone = view.findViewById(R.id.til_reader_phone);
        etName = view.findViewById(R.id.et_reader_name);
        etEmail = view.findViewById(R.id.et_reader_email);
        etPhone = view.findViewById(R.id.et_reader_phone);
        cbConsent = view.findViewById(R.id.cb_reader_consent);
        tvConsentError = view.findViewById(R.id.tv_consent_error);
        tvEmpty = view.findViewById(R.id.tv_readers_empty);
        rvReaders = view.findViewById(R.id.rv_readers);

        adapter = new ReaderAdapter();
        rvReaders.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvReaders.setAdapter(adapter);

        view.findViewById(R.id.btn_add_reader).setOnClickListener(v -> registerReader());
        loadReaders();
    }

    private void registerReader() {
        tilName.setError(null);
        tilEmail.setError(null);
        tilPhone.setError(null);
        tvConsentError.setVisibility(View.GONE);

        String name = etName.getText() == null ? "" : etName.getText().toString();
        String email = etEmail.getText() == null ? "" : etEmail.getText().toString();
        String phone = etPhone.getText() == null ? "" : etPhone.getText().toString();
        boolean consent = cbConsent.isChecked();

        try {
            Reader created = readerService.registerReader(name, email, phone, consent);
            etName.setText("");
            etEmail.setText("");
            etPhone.setText("");
            cbConsent.setChecked(false);

            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).showBanner(
                        "Đã cấp thẻ " + created.getMaThe() + " cho độc giả " + created.getHoTen(), false);
            }
            loadReaders();
        } catch (ValidationException ex) {
            Map<String, String> errors = ex.getFieldErrors();
            if (errors.containsKey(ReaderService.FIELD_HO_TEN)) {
                tilName.setError(errors.get(ReaderService.FIELD_HO_TEN));
            }
            if (errors.containsKey(ReaderService.FIELD_EMAIL)) {
                tilEmail.setError(errors.get(ReaderService.FIELD_EMAIL));
            }
            if (errors.containsKey(ReaderService.FIELD_SDT)) {
                tilPhone.setError(errors.get(ReaderService.FIELD_SDT));
            }
            if (errors.containsKey(ReaderService.FIELD_DONG_Y)) {
                tvConsentError.setText(errors.get(ReaderService.FIELD_DONG_Y));
                tvConsentError.setVisibility(View.VISIBLE);
            }
        } catch (Exception ex) {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).handleUnexpectedError("RegisterReader", ex);
            }
        }
    }

    private void loadReaders() {
        try {
            List<Reader> list = readerService.getAllReaders();
            if (list.isEmpty()) {
                tvEmpty.setVisibility(View.VISIBLE);
                rvReaders.setVisibility(View.GONE);
            } else {
                tvEmpty.setVisibility(View.GONE);
                rvReaders.setVisibility(View.VISIBLE);
                adapter.submitList(list);
            }
        } catch (Exception ex) {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).handleUnexpectedError("LoadReaders", ex);
            }
        }
    }
}
