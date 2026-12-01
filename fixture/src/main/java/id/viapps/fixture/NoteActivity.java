package id.viapps.fixture;

import android.app.Activity;
import android.os.Bundle;
import android.widget.*;

public class NoteActivity extends Activity {
  @Override
  public void onCreate(Bundle b) {
    super.onCreate(b);
    LinearLayout box = new LinearLayout(this);
    box.setOrientation(1);
    box.setPadding(32, 64, 32, 32);
    EditText note = new EditText(this);
    note.setId(12345);
    note.setHint("Account / private note");
    note.setText(getPreferences(0).getString("note", ""));
    Button save = new Button(this);
    save.setText("Save");
    save.setOnClickListener(
        v -> {
          getPreferences(0).edit().putString("note", note.getText().toString()).commit();
          Toast.makeText(this, "Saved", 0).show();
        });
    box.addView(note);
    box.addView(save);
    setContentView(box);
  }
}
