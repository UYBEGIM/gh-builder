package com.alive.checkin;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class ContactsActivity extends Activity {

    private DBHelper db;
    private ListView listView;
    private TextView textEmpty;
    private TextView textCount;
    private ArrayAdapter<String> adapter;
    private final List<String> rows = new ArrayList<String>();
    private final List<DBHelper.Contact> contacts = new ArrayList<DBHelper.Contact>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            setContentView(R.layout.activity_contacts);
            db = new DBHelper(this);
            listView = (ListView) findViewById(R.id.listContacts);
            textEmpty = (TextView) findViewById(R.id.textEmpty);
            textCount = (TextView) findViewById(R.id.textCount);
            Button btnAdd = (Button) findViewById(R.id.btnAddContact);
            Button btnBack = (Button) findViewById(R.id.btnBack);

            adapter = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, rows);
            if (listView != null) {
                listView.setAdapter(adapter);
                listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
                    @Override
                    public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                        try {
                            if (position >= 0 && position < contacts.size()) {
                                showItemMenu(contacts.get(position));
                            }
                        } catch (Throwable ignored) {
                        }
                    }
                });
            }

            if (btnAdd != null) {
                btnAdd.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        try {
                            if (contacts.size() >= DBHelper.MAX_CONTACTS) {
                                toast(getString(R.string.contacts_max, DBHelper.MAX_CONTACTS));
                                return;
                            }
                            showEditDialog(null);
                        } catch (Throwable ignored) {
                        }
                    }
                });
            }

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

            refresh();
        } catch (Throwable ignored) {
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        try {
            refresh();
        } catch (Throwable ignored) {
        }
    }

    private void refresh() {
        try {
            contacts.clear();
            if (db != null) {
                List<DBHelper.Contact> list = db.getContacts();
                if (list != null) {
                    contacts.addAll(list);
                }
            }
            rows.clear();
            for (int i = 0; i < contacts.size(); i++) {
                DBHelper.Contact c = contacts.get(i);
                if (c == null) {
                    continue;
                }
                String name = c.name == null ? "" : c.name;
                String phone = c.phone == null ? "" : c.phone;
                rows.add((i + 1) + ". " + name + "  " + phone);
            }
            if (adapter != null) {
                adapter.notifyDataSetChanged();
            }
            if (textEmpty != null) {
                textEmpty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
            }
            if (textCount != null) {
                textCount.setText(getString(R.string.contacts_count, contacts.size(), DBHelper.MAX_CONTACTS));
            }
        } catch (Throwable ignored) {
        }
    }

    private void showItemMenu(final DBHelper.Contact contact) {
        try {
            if (contact == null) {
                return;
            }
            String title = (contact.name == null ? "" : contact.name) + "  " + (contact.phone == null ? "" : contact.phone);
            String[] items = new String[]{getString(R.string.edit), getString(R.string.delete)};
            new AlertDialog.Builder(this)
                    .setTitle(title)
                    .setItems(items, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            try {
                                if (which == 0) {
                                    showEditDialog(contact);
                                } else {
                                    confirmDelete(contact);
                                }
                            } catch (Throwable ignored) {
                            }
                        }
                    })
                    .setNegativeButton(R.string.cancel, null)
                    .show();
        } catch (Throwable ignored) {
        }
    }

    private void confirmDelete(final DBHelper.Contact contact) {
        try {
            if (contact == null) {
                return;
            }
            new AlertDialog.Builder(this)
                    .setTitle(R.string.delete)
                    .setMessage(R.string.contacts_delete_confirm)
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.delete, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            try {
                                if (db != null) {
                                    db.deleteContact(contact.id);
                                }
                                toast(getString(R.string.contacts_deleted));
                                refresh();
                            } catch (Throwable ignored) {
                            }
                        }
                    })
                    .show();
        } catch (Throwable ignored) {
        }
    }

    private void showEditDialog(final DBHelper.Contact editing) {
        try {
            final LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            int pad = dp(20);
            box.setPadding(pad, pad, pad, pad);

            final EditText etName = new EditText(this);
            etName.setHint(R.string.contact_name_hint);
            etName.setInputType(InputType.TYPE_CLASS_TEXT);
            etName.setSingleLine(true);
            box.addView(etName);

            final EditText etPhone = new EditText(this);
            etPhone.setHint(R.string.contact_phone_hint);
            etPhone.setInputType(InputType.TYPE_CLASS_PHONE);
            etPhone.setSingleLine(true);
            box.addView(etPhone);

            if (editing != null) {
                etName.setText(editing.name == null ? "" : editing.name);
                etPhone.setText(editing.phone == null ? "" : editing.phone);
            }

            new AlertDialog.Builder(this)
                    .setTitle(editing == null ? R.string.contact_add_title : R.string.contact_edit_title)
                    .setView(box)
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.save, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            try {
                                saveContact(editing, etName.getText().toString(), etPhone.getText().toString());
                            } catch (Throwable ignored) {
                            }
                        }
                    })
                    .show();
        } catch (Throwable ignored) {
        }
    }

    private void saveContact(DBHelper.Contact editing, String rawName, String rawPhone) {
        try {
            String name = rawName == null ? "" : rawName.trim();
            String phone = rawPhone == null ? "" : rawPhone.trim();
            if (name.length() == 0 || name.length() > 20) {
                toast(getString(R.string.contacts_invalid_name));
                return;
            }
            if (!isValidPhone(phone)) {
                toast(getString(R.string.contacts_invalid_phone));
                return;
            }
            if (db == null) {
                return;
            }
            if (editing == null) {
                if (contacts.size() >= DBHelper.MAX_CONTACTS) {
                    toast(getString(R.string.contacts_max, DBHelper.MAX_CONTACTS));
                    return;
                }
                db.addContact(name, phone);
                toast(getString(R.string.contacts_saved));
            } else {
                db.updateContact(editing.id, name, phone);
                toast(getString(R.string.contacts_updated));
            }
            refresh();
        } catch (Throwable ignored) {
        }
    }

    private boolean isValidPhone(String phone) {
        try {
            if (phone == null) {
                return false;
            }
            return phone.matches("^[0-9+][0-9\\- ]{4,19}$");
        } catch (Throwable t) {
            return false;
        }
    }

    private void toast(String text) {
        try {
            Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {
        }
    }

    private int dp(int value) {
        try {
            return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                    getResources().getDisplayMetrics());
        } catch (Throwable t) {
            return value * 2;
        }
    }
}