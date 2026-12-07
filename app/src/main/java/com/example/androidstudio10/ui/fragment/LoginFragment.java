package com.example.androidstudio10.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.example.androidstudio10.MainActivity;
import com.example.androidstudio10.R;
import com.example.androidstudio10.domain.service.AuthService;
import com.example.androidstudio10.domain.service.BusinessException;
import com.example.androidstudio10.domain.service.ValidationException;
import com.example.androidstudio10.ui.LibraryAppContainer;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/**
 * MH-01: Màn hình Đăng nhập (FR-08, NFR-08, NFR-12).
 */
public class LoginFragment extends Fragment {

    private TextInputLayout tilUsername;
    private TextInputLayout tilPassword;
    private TextInputEditText etUsername;
    private TextInputEditText etPassword;
    private TextView tvLoginError;
    private AuthService authService;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_login, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        authService = LibraryAppContainer.getInstance(requireContext()).getAuthService();

        tilUsername = view.findViewById(R.id.til_username);
        tilPassword = view.findViewById(R.id.til_password);
        etUsername = view.findViewById(R.id.et_username);
        etPassword = view.findViewById(R.id.et_password);
        tvLoginError = view.findViewById(R.id.tv_login_error);

        view.findViewById(R.id.btn_login).setOnClickListener(v -> attemptLogin());
        view.findViewById(R.id.btn_create_librarian).setOnClickListener(v -> showCreateLibrarianDialog());
    }

    private void attemptLogin() {
        tvLoginError.setVisibility(View.GONE);
        tilUsername.setError(null);
        tilPassword.setError(null);

        String username = etUsername.getText() == null ? "" : etUsername.getText().toString();
        String password = etPassword.getText() == null ? "" : etPassword.getText().toString();

        try {
            authService.login(username, password);
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).onLoginSuccess();
            }
        } catch (BusinessException ex) {
            // FR-08.2: thông báo chung, không nêu rõ sai ô nào
            tvLoginError.setText(ex.getMessage());
            tvLoginError.setVisibility(View.VISIBLE);
        } catch (Exception ex) {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).handleUnexpectedError("Login", ex);
            }
        }
    }

    private void showCreateLibrarianDialog() {
        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        layout.setPadding(pad, pad, pad, 0);

        EditText etNewUser = new EditText(requireContext());
        etNewUser.setHint("Tên đăng nhập thủ thư mới");
        layout.addView(etNewUser);

        EditText etNewPass = new EditText(requireContext());
        etNewPass.setHint("Mật khẩu (>= 6 ký tự)");
        etNewPass.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        layout.addView(etNewPass);

        new AlertDialog.Builder(requireContext())
                .setTitle("Tạo tài khoản thủ thư (Quản trị CNTT)")
                .setView(layout)
                .setNegativeButton("Huỷ", null)
                .setPositiveButton("Tạo tài khoản", (d, w) -> {
                    try {
                        authService.createLibrarian(etNewUser.getText().toString(), etNewPass.getText().toString());
                        if (getActivity() instanceof MainActivity) {
                            ((MainActivity) getActivity()).showBanner(
                                    "Đã tạo tài khoản thủ thư: " + etNewUser.getText().toString().trim(), false);
                        }
                    } catch (ValidationException ex) {
                        String msg = ex.getFieldErrors().values().iterator().next();
                        tvLoginError.setText(msg);
                        tvLoginError.setVisibility(View.VISIBLE);
                    } catch (Exception ex) {
                        if (getActivity() instanceof MainActivity) {
                            ((MainActivity) getActivity()).handleUnexpectedError("CreateLibrarian", ex);
                        }
                    }
                })
                .show();
    }
}
