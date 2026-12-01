package id.viapps.clone;

import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.Intent;
import android.os.Bundle;

public class ProvisionActivity extends Activity {
  @Override
  public void onCreate(Bundle b) {
    super.onCreate(b);
    if (android.os.Build.VERSION.SDK_INT >= 29 && DevicePolicyManager.ACTION_GET_PROVISIONING_MODE.equals(getIntent().getAction())) {
      Intent r = new Intent();
      r.putExtra(
          DevicePolicyManager.EXTRA_PROVISIONING_MODE,
          DevicePolicyManager.PROVISIONING_MODE_MANAGED_PROFILE);
      setResult(RESULT_OK, r);
    } else {
      ProfileAdmin.configure(this);
      setResult(RESULT_OK);
    }
    finish();
  }
}
