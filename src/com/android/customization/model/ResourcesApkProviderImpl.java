/*
 * Copyright (C) 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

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

public class ResourcesApkProviderImpl implements ResourcesApkProvider {
    private static final String TAG = "ResourcesApkProvider";

    protected final Context mContext;
    protected final String mStubPackageName;
    protected final Resources mStubApkResources;

    public ResourcesApkProviderImpl(Context context, String stubPackageName) {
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

    @Override
    @Nullable
    public String[] getItemsFromStub(String arrayName) {
        int themesListResId = mStubApkResources.getIdentifier(arrayName, "array",
                mStubPackageName);
        if (themesListResId != 0) {
            return mStubApkResources.getStringArray(themesListResId);
        } else {
            return null;
        }
    }

    @Override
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

    @Override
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

    @Override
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

    @Override
    public boolean isAvailable() {
        return mStubApkResources != null;
    }
}
