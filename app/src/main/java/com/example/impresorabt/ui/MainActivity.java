package com.example.impresorabt.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.impresorabt.R;
import com.example.impresorabt.config.PaperWidth;
import com.example.impresorabt.config.PrinterConfig;
import com.example.impresorabt.databinding.ActivityMainBinding;
import com.example.impresorabt.escpos.Alignment;
import com.example.impresorabt.escpos.BitmapConverter;
import com.example.impresorabt.escpos.MonochromeImage;
import com.example.impresorabt.escpos.TextSize;
import com.example.impresorabt.ticket.TextStyle;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Pantalla principal. Solo observa el {@link MainViewModel} y le delega acciones;
 * no contiene lógica de Bluetooth ni de ESC/POS.
 */
public class MainActivity extends AppCompatActivity {

    private static final String[] BT_PERMISSIONS = {
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.BLUETOOTH_SCAN
    };

    private ActivityMainBinding binding;
    private MainViewModel viewModel;
    private ArrayAdapter<DeviceItem> devicesAdapter;
    private final List<DeviceItem> devices = new ArrayList<>();

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(),
                    this::onPermissionsResult);

    private final ActivityResultLauncher<PickVisualMediaRequest> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) viewModel.loadImage(uri);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        setSupportActionBar(binding.toolbar);

        viewModel = new ViewModelProvider(this).get(MainViewModel.class);

        devicesAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, devices);
        devicesAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerDevices.setAdapter(devicesAdapter);

        setupListeners();
        observeViewModel();

        if (hasAllPermissions()) {
            refreshDevices();
        } else {
            permissionLauncher.launch(BT_PERMISSIONS);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Al volver de Configuración o de los ajustes de Bluetooth.
        viewModel.reloadConfig();
        if (hasAllPermissions()) refreshDevices();
    }

    private void setupListeners() {
        binding.btnRefresh.setOnClickListener(v -> {
            if (hasAllPermissions()) refreshDevices();
            else permissionLauncher.launch(BT_PERMISSIONS);
        });
        binding.btnConnect.setOnClickListener(v -> {
            Object selected = binding.spinnerDevices.getSelectedItem();
            if (selected instanceof DeviceItem) viewModel.connect((DeviceItem) selected);
        });
        binding.btnDisconnect.setOnClickListener(v -> viewModel.disconnect());

        binding.btnPrintText.setOnClickListener(v ->
                viewModel.printText(textOf(binding.editText.getText()), currentStyle()));
        binding.btnPrintSample.setOnClickListener(v -> viewModel.printSample());
        binding.btnFeedCut.setOnClickListener(v -> viewModel.feedAndCut());

        binding.btnPickImage.setOnClickListener(v -> pickImageLauncher.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));
        binding.btnPrintImage.setOnClickListener(v -> viewModel.printImage());

        binding.btnSendHex.setOnClickListener(v -> viewModel.sendHex(textOf(binding.editHex.getText())));
        binding.btnClearLog.setOnClickListener(v -> viewModel.clearLog());
    }

    private void observeViewModel() {
        viewModel.getState().observe(this, this::renderState);
        viewModel.getConfig().observe(this, this::renderConfig);
        viewModel.getLog().observe(this, lines -> binding.txtLog.setText(String.join("\n", lines)));
        viewModel.getImage().observe(this, this::renderImage);
    }

    private void renderState(@NonNull ConnectionState state) {
        int label;
        switch (state) {
            case CONNECTING: label = R.string.state_connecting; break;
            case CONNECTED: label = R.string.state_connected; break;
            case PRINTING: label = R.string.state_printing; break;
            default: label = R.string.state_disconnected;
        }
        binding.chipState.setText(label);

        boolean idle = state == ConnectionState.DISCONNECTED;
        boolean canSend = state.canSend();
        binding.btnConnect.setEnabled(idle && !devices.isEmpty());
        binding.spinnerDevices.setEnabled(idle);
        binding.btnRefresh.setEnabled(idle);
        binding.btnDisconnect.setEnabled(!idle && state != ConnectionState.CONNECTING);
        binding.btnPrintText.setEnabled(canSend);
        binding.btnPrintSample.setEnabled(canSend);
        binding.btnFeedCut.setEnabled(canSend);
        binding.btnPrintImage.setEnabled(canSend && viewModel.getImage().getValue() != null);
        binding.btnSendHex.setEnabled(canSend);
    }

    private void renderConfig(@NonNull PrinterConfig config) {
        String paper = config.getPaperWidth() == PaperWidth.MM_58 ? "58 mm" : "80 mm";
        binding.txtPaperInfo.setText(getString(R.string.paper_info, paper,
                config.getCharsPerLine(), config.getDotsPerLine()));
    }

    private void renderImage(MonochromeImage img) {
        boolean has = img != null;
        binding.imgPreview.setVisibility(has ? View.VISIBLE : View.GONE);
        binding.txtImageInfo.setVisibility(has ? View.VISIBLE : View.GONE);
        if (has) {
            binding.imgPreview.setImageBitmap(BitmapConverter.toPreviewBitmap(img));
            binding.txtImageInfo.setText(img.getWidth() + " x " + img.getHeight() + " px");
        }
        ConnectionState s = viewModel.getState().getValue();
        binding.btnPrintImage.setEnabled(has && s != null && s.canSend());
    }

    private void refreshDevices() {
        devices.clear();
        if (!viewModel.isBluetoothEnabled()) {
            showDevicesHint(getString(R.string.bt_disabled));
        } else {
            devices.addAll(viewModel.getPairedDevices());
            showDevicesHint(devices.isEmpty() ? getString(R.string.no_devices) : null);
        }
        devicesAdapter.notifyDataSetChanged();

        // Preseleccionar el último dispositivo usado.
        PrinterConfig cfg = viewModel.getConfig().getValue();
        String last = cfg != null ? cfg.getLastDeviceAddress() : null;
        for (int i = 0; i < devices.size(); i++) {
            if (devices.get(i).address.equals(last)) {
                binding.spinnerDevices.setSelection(i);
                break;
            }
        }
        ConnectionState s = viewModel.getState().getValue();
        if (s != null) renderState(s);
    }

    private void showDevicesHint(String text) {
        binding.txtDevicesHint.setVisibility(text == null ? View.GONE : View.VISIBLE);
        binding.txtDevicesHint.setText(text);
    }

    private void onPermissionsResult(Map<String, Boolean> result) {
        if (hasAllPermissions()) {
            refreshDevices();
        } else {
            showDevicesHint(getString(R.string.permission_denied));
        }
    }

    private boolean hasAllPermissions() {
        for (String p : BT_PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(this, p) != PackageManager.PERMISSION_GRANTED) return false;
        }
        return true;
    }

    @NonNull
    private TextStyle currentStyle() {
        Alignment align;
        int checked = binding.toggleAlign.getCheckedButtonId();
        if (checked == R.id.btnAlignCenter) align = Alignment.CENTER;
        else if (checked == R.id.btnAlignRight) align = Alignment.RIGHT;
        else align = Alignment.LEFT;
        return new TextStyle(align,
                binding.chkBold.isChecked(),
                binding.chkUnderline.isChecked(),
                binding.chkDouble.isChecked() ? TextSize.DOUBLE : TextSize.NORMAL);
    }

    @NonNull
    private static String textOf(CharSequence cs) {
        return cs == null ? "" : cs.toString();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
