package id.viapps.clone;

import android.app.admin.*;
import android.content.*;
import android.os.*;

public class ProfileAdmin extends DeviceAdminReceiver {
  public static ComponentName component(Context c) {
    return new ComponentName(c, ProfileAdmin.class);
  }

  public static boolean owns(Context c) {
    return c.getSystemService(DevicePolicyManager.class).isProfileOwnerApp(c.getPackageName());
  }

  public static void configure(Context c) {
    if (!owns(c)) return;
    DevicePolicyManager d = c.getSystemService(DevicePolicyManager.class);
    ComponentName a = component(c);
    d.setProfileName(a, "ViApps Clone");
    d.setProfileEnabled(a);
    updateRouting(c);
  }

  public static void updateRouting(Context c) {
    if (!owns(c)) return;
    DevicePolicyManager d = c.getSystemService(DevicePolicyManager.class);
    ComponentName a = component(c);
    // Provisioning disables sideloading by default on some releases. This policy
    // belongs only to our own managed profile; Android still verifies packages
    // and presents any required per-installer consent.
    d.clearUserRestriction(a, UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES);
    d.clearCrossProfileIntentFilters(a);
    IntentFilter filter = new IntentFilter("id.viapps.clone.IMPORT");
    filter.addCategory(Intent.CATEGORY_DEFAULT);
    try {
      filter.addDataType("application/zip");
    } catch (IntentFilter.MalformedMimeTypeException e) {
      throw new IllegalStateException(e);
    }
    d.addCrossProfileIntentFilter(a, filter, DevicePolicyManager.FLAG_MANAGED_CAN_ACCESS_PARENT);
  }

  @Override
  public void onProfileProvisioningComplete(Context c, Intent i) {
    configure(c);
  }
}
