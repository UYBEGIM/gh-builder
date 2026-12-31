package com.alive.checkin;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HistoryActivity extends Activity {

    private DBHelper db;
    private ListView listView;
    private TextView textEmpty;
    private ArrayAdapter<String> adapter;
    private final List<String> rows = new ArrayList<String>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            setContentView(R.layout.activity_history);
            db = new DBHelper(this);
            listView = (ListView) findViewById(R.id.listHistory);
            textEmpty = (TextView) findViewById(R.id.textEmpty);

            adapter = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, rows);
            if (listView != null) {
                listView.setAdapter(adapter);
            }
            Button btnBack = (Button) findViewById(R.id.btnBack);
            if (btnBack != null) {
                btnBack.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        try {
                            finish();
                        } catch (Throwable ignored) {
                        }
                    }
                });
            }
            load();
        } catch (Throwable ignored) {
        }
    }

    private void load() {
        try {
            rows.clear();
            SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
            if (db != null) {
                List<DBHelper.Record> list = db.getHistory(200);
                if (list != null) {
                    for (int i = 0; i < list.size(); i++) {
                        DBHelper.Record r = list.get(i);
                        if (r == null) {
                            continue;
                        }
                        String timeText;
                        try {
                            timeText = fmt.format(new Date(r.time));
                        } catch (Throwable t) {
                            timeText = String.valueOf(r.time);
                        }
                        String status = r.status == null ? "" : r.status;
                        rows.add(timeText + "    " + status);
                    }
                }
            }
            if (adapter != null) {
                adapter.notifyDataSetChanged();
            }
            if (textEmpty != null) {
                textEmpty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
            }
        } catch (Throwable ignored) {
        }
    }
}