package com.discuz.foxapp;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

/**
 * Server list activity - allows user to input domain/address and manage history.
 */
public class ServerListActivity extends AppCompatActivity {

    private EditText etServerInput;
    private MaterialButton btnConnect;
    private RecyclerView recyclerView;
    private ServerListAdapter adapter;
    private ServerPrefs serverPrefs;
    private TextView tvEmpty;
    private LinearLayout layoutList;
    private ImageButton btnClearAll;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Status bar color
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            Window window = getWindow();
            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            window.setStatusBarColor(getResources().getColor(R.color.fox_status_bar));
        }

        setContentView(R.layout.activity_server_list);

        // Init views
        Toolbar toolbar = findViewById(R.id.toolbarServerList);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        etServerInput = findViewById(R.id.etServerInput);
        btnConnect = findViewById(R.id.btnConnect);
        recyclerView = findViewById(R.id.recyclerServers);
        tvEmpty = findViewById(R.id.tvEmptyHint);
        layoutList = findViewById(R.id.layoutServerList);
        btnClearAll = findViewById(R.id.btnClearAll);
        TextView tvToolbarTitle = findViewById(R.id.tvServerListTitle);

        tvToolbarTitle.setText(getString(R.string.server_manager));

        serverPrefs = new ServerPrefs(this);

        // Setup input field
        etServerInput.setInputType(InputType.TYPE_TEXT_VARIATION_URI);
        etServerInput.setHint(getString(R.string.hint_server_url));
        etServerInput.setImeOptions(EditorInfo.IME_ACTION_GO);

        // Auto-fill last server
        String lastServer = serverPrefs.getLastServer();
        if (lastServer != null && !lastServer.isEmpty()) {
            etServerInput.setText(lastServer);
            etServerInput.setSelection(lastServer.length());
        }

        // Connect button
        btnConnect.setOnClickListener(v -> connectToServer());

        // Input action (Enter key)
        etServerInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO ||
                    (event != null && event.getAction() == android.view.KeyEvent.ACTION_DOWN && event.getKeyCode() == android.view.KeyEvent.KEYCODE_ENTER)) {
                connectToServer();
                return true;
            }
            return false;
        });

        // Input text watcher - enable/disable connect button
        etServerInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                String text = s.toString().trim();
                btnConnect.setEnabled(!text.isEmpty());
            }
        });

        // Setup RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setHasFixedSize(true);

        loadServerList();

        // Clear all button
        btnClearAll.setOnClickListener(v -> {
            new MaterialAlertDialogBuilder(this)
                    .setTitle(getString(R.string.clear_history_title))
                    .setMessage(getString(R.string.clear_history_message))
                    .setPositiveButton(getString(R.string.confirm), (dialog, which) -> {
                        serverPrefs.clearAll();
                        loadServerList();
                    })
                    .setNegativeButton(getString(R.string.cancel), null)
                    .show();
        });
    }

    private void connectToServer() {
        String url = etServerInput.getText().toString().trim();
        if (url.isEmpty()) return;

        // Save to history
        serverPrefs.saveServer(url);

        // Launch MainActivity with this URL
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra(MainActivity.EXTRA_SERVER_URL, url);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }

    private void loadServerList() {
        List<String> servers = serverPrefs.getServerList();

        if (servers.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
            btnClearAll.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
            btnClearAll.setVisibility(View.VISIBLE);

            adapter = new ServerListAdapter(
                    servers,
                    server -> {
                        // Click on server - fill input and connect
                        etServerInput.setText(server);
                        connectToServer();
                    },
                    (server, position) -> {
                        // Delete server
                        serverPrefs.deleteServer(server);
                        adapter.removeItem(position);
                        // Refresh empty state
                        if (adapter.getItemCount() == 0) {
                            loadServerList();
                        }
                    }
            );
            recyclerView.setAdapter(adapter);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadServerList();
    }
}
