package com.android.customization.model;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.PackageManager.NameNotFoundException;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.util.Log;

import androidx.annotation.ColorInt;
import androidx.annotation.Nullable;

public class ResourcesApkProvider {
    private static final String TAG = "ResourcesApkProvider";

    protected final Context mContext;
    protected final String mStubPackageName;
    protected final Resources mStubApkResources;

    public ResourcesApkProvider(Context context, String stubPackageName) {
        mContext = context;
        mStubPackageName = stubPackageName;
        if (TextUtils.isEmpty(mStubPackageName)) {
            mStubApkResources = null;
        } else {
            Resources apkResources = null;
            try {
                PackageManager pm = mContext.getPackageManager();
                ApplicationInfo stubAppInfo = pm.getApplicationInfo(mStubPackageName,
                        PackageManager.GET_META_DATA | PackageManager.MATCH_SYSTEM_ONLY);
                if (stubAppInfo != null) {
                    apkResources = pm.getResourcesForApplication(stubAppInfo);
                }
            } catch (NameNotFoundException e) {
                Log.w(TAG, String.format("Stub APK for %s not found.", mStubPackageName));
            } finally {
                mStubApkResources = apkResources;
            }
        }
    }

    /**
     * Gets a string array resource from the stub aok.
     */
    @Nullable
    public String[] getItemsFromStub(String arrayName) {
        int themesListResId = mStubApkResources.getIdentifier(arrayName, "array",  mStubPackageName);
        if (themesListResId != 0) {
            return mStubApkResources.getStringArray(themesListResId);
        } else {
            return null;
        }
    }

    /**
     * Gets a string resource from the stub aok.
     */
    @Nullable
    public String getItemStringFromStub(String prefix, String itemName) {
        int resourceId = mStubApkResources.getIdentifier(String.format("%s%s", prefix, itemName),
                "string", mStubPackageName);
        if (resourceId != 0) {
            return mStubApkResources.getString(resourceId);
        } else {
            return null;
        }
    }

    /**
     * Gets a drawable resource from the stub aok.
     */
    @Nullable
    public Drawable getItemDrawableFromStub(String prefix, String itemName) {
        int resourceId = mStubApkResources.getIdentifier(String.format("%s%s", prefix, itemName),
                "drawable", mStubPackageName);
        if (resourceId != 0) {
            return mStubApkResources.getDrawable(resourceId, null);
        } else {
            return null;
        }
    }

    /**
     * Gets a color resource from the stub aok.
     */
    @Nullable
    @ColorInt
    public Integer getItemColorFromStub(String prefix, String itemName) {
        int resourceId = mStubApkResources.getIdentifier(String.format("%s%s", prefix, itemName),
                "color", mStubPackageName);
        if (resourceId != 0) {
            return mStubApkResources.getColor(resourceId, null);
        } else {
            return null;
        }
    }

    public boolean isAvailable() {
        return mStubApkResources != null;
    }
}
