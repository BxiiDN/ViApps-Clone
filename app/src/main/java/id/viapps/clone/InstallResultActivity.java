package id.viapps.clone;

import android.app.Activity;
import android.content.*;
import android.content.pm.PackageInstaller;
import android.os.Bundle;
import android.widget.Toast;

public class InstallResultActivity extends Activity {
  @Override
  public void onCreate(Bundle b) {
    super.onCreate(b);
    handle();
  }

  private void handle() {
    int status =
        getIntent().getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
    if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
      Intent confirm = getIntent().getParcelableExtra(Intent.EXTRA_INTENT);
      if (confirm != null) startActivity(confirm);
      finish();
      return;
    }
    String text =
        status == PackageInstaller.STATUS_SUCCESS
            ? getString(R.string.installed)
            : getString(R.string.install_failed)
                + ": "
                + getIntent().getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
    getSharedPreferences("install", 0)
        .edit()
        .putString("status", text)
        .putInt("code", status)
        .apply();
    Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP));
    finish();
  }
}
