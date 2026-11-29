package com.example.shiftpro;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class SickDaysActivity extends AppCompatActivity {

    private EditText etSickDate;
    private EditText etSickReason;
    private EditText etSickPay;
    private Button btnAddSickDay;
    private Button btnHome;
    private ListView lvSickDays;
    private DatabaseReference sickRef;
    private List<SickDayModel> sickList;
    private SickAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sick_days);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("ניהול ימי מחלה");
        }

        sickRef = FirebaseDatabase.getInstance().getReference("sick_days");

        etSickDate = (EditText) findViewById(R.id.etSickDate);
        etSickReason = (EditText) findViewById(R.id.etSickReason);
        etSickPay = (EditText) findViewById(R.id.etSickPay);
        btnAddSickDay = (Button) findViewById(R.id.btnAddSickDay);
        btnHome = (Button) findViewById(R.id.btnHome);
        lvSickDays = (ListView) findViewById(R.id.lvSickDays);

        sickList = new ArrayList<>();
        adapter = new SickAdapter();
        lvSickDays.setAdapter(adapter);

        String currentDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        etSickDate.setText(currentDate);

        btnAddSickDay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                addSickDayToFirebase();
            }
        });

        btnHome.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(SickDaysActivity.this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
            }
        });

        lvSickDays.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                final SickDayModel selectedSick = sickList.get(position);
                new AlertDialog.Builder(SickDaysActivity.this)
                        .setTitle("מחיקת יום מחלה")
                        .setMessage("האם ברצונך למחוק רישום זה?")
                        .setPositiveButton("כן", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                if (selectedSick.getId() != null) {
                                    sickRef.child(selectedSick.getId()).removeValue().addOnCompleteListener(task -> {
                                        if (task.isSuccessful()) {
                                            Toast.makeText(SickDaysActivity.this, "הרישום נמחק", Toast.LENGTH_SHORT).show();
                                        }
                                    });
                                }
                            }
                        })
                        .setNegativeButton("לא", null)
                        .show();
            }
        });

        loadSickDaysFromFirebase();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            Intent intent = new Intent(SickDaysActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void addSickDayToFirebase() {
        String date = etSickDate.getText().toString().trim();
        String reason = etSickReason.getText().toString().trim();
        String payStr = etSickPay.getText().toString().trim();

        if (date.equals("") || reason.equals("")) {
            Toast.makeText(SickDaysActivity.this, "נא למלא תאריך וסיבה", Toast.LENGTH_SHORT).show();
            return;
        }

        double compensation = payStr.equals("") ? 0.0 : Double.parseDouble(payStr);

        String sickId = sickRef.push().getKey();
        if (sickId == null) {
            sickId = String.valueOf(System.currentTimeMillis());
        }

        SickDayModel sickDay = new SickDayModel(sickId, date, reason, compensation);

        sickRef.child(sickId).setValue(sickDay).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Toast.makeText(SickDaysActivity.this, "יום המחלה נוסף בהצלחה בפיירבייס!", Toast.LENGTH_SHORT).show();
                etSickReason.setText("");
                etSickPay.setText("");
            } else {
                Toast.makeText(SickDaysActivity.this, "שגיאה בהוספת יום המחלה", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadSickDaysFromFirebase() {
        sickRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                sickList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    SickDayModel sick = ds.getValue(SickDayModel.class);
                    if (sick != null) {
                        sickList.add(sick);
                    }
                }
                Collections.reverse(sickList);
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(SickDaysActivity.this, "שגיאה בטעינת נתונים", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private class SickAdapter extends ArrayAdapter<SickDayModel> {
        public SickAdapter() {
            super(SickDaysActivity.this, R.layout.item_sick_day, sickList);
        }

        @NonNull
        @Override
        public View getView(int position, View convertView, @NonNull ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(getContext()).inflate(R.layout.item_sick_day, parent, false);
            }

            SickDayModel sick = getItem(position);

            TextView tvDate = (TextView) convertView.findViewById(R.id.tvSickDate);
            TextView tvPay = (TextView) convertView.findViewById(R.id.tvSickPay);
            TextView tvReason = (TextView) convertView.findViewById(R.id.tvSickReason);

            if (sick != null) {
                tvDate.setText(sick.getDate());
                tvPay.setText(String.format("₪%.2f", sick.getCompensation()));
                tvReason.setText("סיבה: " + sick.getReason());
            }

            return convertView;
        }
    }
}
