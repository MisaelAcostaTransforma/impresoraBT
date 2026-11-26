package com.example.impresorabt.ui;

import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.impresorabt.R;
import com.example.impresorabt.config.PaperWidth;
import com.example.impresorabt.config.PrinterConfig;
import com.example.impresorabt.config.PrinterConfigRepository;
import com.example.impresorabt.databinding.ActivitySettingsBinding;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/**
 * Formulario para editar {@link PrinterConfig}. La validación la hace
 * {@link PrinterConfig.Builder#build()}; aquí solo se muestran los errores.
 */
public class SettingsActivity extends AppCompatActivity {

    private ActivitySettingsBinding binding;
    private PrinterConfigRepository repository;
    private PrinterConfig loaded;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivitySettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.settingsRoot, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        repository = new PrinterConfigRepository(this);
        loaded = repository.load();
        if (savedInstanceState == null) fill(loaded);

        binding.btnSave.setOnClickListener(v -> save());
        binding.btnDefaults.setOnClickListener(v -> fill(PrinterConfig.defaults()));
    }

    private void fill(@NonNull PrinterConfig c) {
        binding.groupPaper.check(c.getPaperWidth() == PaperWidth.MM_80 ? R.id.radio80 : R.id.radio58);
        binding.editCharset.setText(c.getCharsetName());
        binding.editCodePage.setText(String.valueOf(c.getCodePage()));
        binding.editChunkSize.setText(String.valueOf(c.getChunkSize()));
        binding.editChunkDelay.setText(String.valueOf(c.getChunkDelayMs()));
        binding.editFeed.setText(String.valueOf(c.getFeedLinesBeforeCut()));
        binding.editTimeout.setText(String.valueOf(c.getConnectTimeoutMs()));
        binding.switchAutoCut.setChecked(c.isAutoCut());
    }

    private void save() {
        clearErrors();
        Integer codePage = readInt(binding.editCodePage, binding.layoutCodePage);
        Integer chunkSize = readInt(binding.editChunkSize, binding.layoutChunkSize);
        Integer chunkDelay = readInt(binding.editChunkDelay, binding.layoutChunkDelay);
        Integer feed = readInt(binding.editFeed, binding.layoutFeed);
        Integer timeout = readInt(binding.editTimeout, binding.layoutTimeout);
        if (codePage == null || chunkSize == null || chunkDelay == null || feed == null || timeout == null) {
            return;
        }
        String charset = binding.editCharset.getText() == null ? "" : binding.editCharset.getText().toString().trim();

        try {
            PrinterConfig config = loaded.toBuilder()
                    .paperWidth(binding.groupPaper.getCheckedRadioButtonId() == R.id.radio80
                            ? PaperWidth.MM_80 : PaperWidth.MM_58)
                    .charsetName(charset)
                    .codePage(codePage)
                    .chunkSize(chunkSize)
                    .chunkDelayMs(chunkDelay)
                    .feedLinesBeforeCut(feed)
                    .connectTimeoutMs(timeout)
                    .autoCut(binding.switchAutoCut.isChecked())
                    .build();
            repository.save(config);
            Toast.makeText(this, R.string.saved, Toast.LENGTH_SHORT).show();
            finish();
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    /** Asocia el mensaje de validación al campo correspondiente. */
    private void showError(String message) {
        if (message == null) message = "Valor inválido";
        TextInputLayout target;
        if (message.startsWith("codePage")) target = binding.layoutCodePage;
        else if (message.startsWith("chunkSize")) target = binding.layoutChunkSize;
        else if (message.startsWith("chunkDelayMs")) target = binding.layoutChunkDelay;
        else if (message.startsWith("feedLinesBeforeCut")) target = binding.layoutFeed;
        else if (message.startsWith("connectTimeoutMs")) target = binding.layoutTimeout;
        else target = binding.layoutCharset;
        target.setError(message);
    }

    private Integer readInt(TextInputEditText edit, TextInputLayout layout) {
        try {
            return Integer.parseInt(edit.getText() == null ? "" : edit.getText().toString().trim());
        } catch (NumberFormatException e) {
            layout.setError("Número inválido");
            return null;
        }
    }

    private void clearErrors() {
        binding.layoutCharset.setError(null);
        binding.layoutCodePage.setError(null);
        binding.layoutChunkSize.setError(null);
        binding.layoutChunkDelay.setError(null);
        binding.layoutFeed.setError(null);
        binding.layoutTimeout.setError(null);
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
