/*
 * Copyright (C) 2024 The Android Open Source Project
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
package com.android.wallpaper

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.android.customization.model.FakeResourcesApkProvider
import com.android.customization.model.color.ColorCustomizationManager
import com.android.customization.model.color.ColorProvider
import com.android.customization.model.theme.OverlayManagerCompat
import com.android.customization.module.CustomizationInjector
import com.android.customization.module.CustomizationPreferences
import com.android.customization.module.logging.TestThemesUserEventLogger
import com.android.customization.module.logging.ThemesUserEventLogger
import com.android.customization.packtheme.domain.interactor.DefaultPackThemeInteractor
import com.android.customization.packtheme.domain.interactor.PackThemeInteractor
import com.android.customization.picker.clock.ai.ClockStyleViewUtil
import com.android.customization.picker.clock.ai.DefaultClockStyleViewUtil
import com.android.customization.picker.clock.data.repository.ClockPickerRepository
import com.android.customization.picker.clock.data.repository.ClockPickerRepositoryImpl
import com.android.customization.picker.clock.data.repository.ClockRegistryProvider
import com.android.customization.picker.color.data.repository.ColorPickerRepository
import com.android.customization.picker.color.data.repository.FakeColorPickerRepository
import com.android.customization.picker.icon.data.repository.FakeIconStyleRepository
import com.android.customization.picker.icon.data.repository.IconStyleRepository
import com.android.customization.testing.TestCustomizationInjector
import com.android.customization.testing.TestDefaultCustomizationPreferences
import com.android.systemui.shared.clocks.ClockRegistry
import com.android.systemui.shared.customization.data.content.CustomizationProviderClient
import com.android.systemui.shared.customization.data.content.CustomizationProviderClientImpl
import com.android.systemui.shared.settings.data.repository.SecureSettingsRepository
import com.android.wallpaper.config.BaseFlags
import com.android.wallpaper.config.DefaultDirectSetWallpaperUtils
import com.android.wallpaper.config.DirectSetWallpaperUtils
import com.android.wallpaper.customization.ui.binder.ThemePickerToolbarBinder
import com.android.wallpaper.customization.ui.util.ThemePickerCustomizationOptionUtil
import com.android.wallpaper.effects.EffectsController
import com.android.wallpaper.effects.FakeEffectsController
import com.android.wallpaper.module.DefaultThirdPartyLiveWallpaperModelFactory
import com.android.wallpaper.module.Injector
import com.android.wallpaper.module.PartnerProvider
import com.android.wallpaper.module.ThirdPartyLiveWallpaperModelFactory
import com.android.wallpaper.module.WallpaperPreferences
import com.android.wallpaper.module.logging.TestUserEventLogger
import com.android.wallpaper.module.logging.UserEventLogger
import com.android.wallpaper.modules.ThemePickerAppModule
import com.android.wallpaper.network.Requester
import com.android.wallpaper.picker.category.domain.interactor.CategoryInteractor
import com.android.wallpaper.picker.category.domain.interactor.CuratedPhotosInteractor
import com.android.wallpaper.picker.category.domain.interactor.OnDeviceWallpapersInteractor
import com.android.wallpaper.picker.category.domain.interactor.ThirdPartyCategoryInteractor
import com.android.wallpaper.picker.category.ui.view.providers.IndividualPickerFactory
import com.android.wallpaper.picker.category.ui.view.providers.implementation.DefaultIndividualPickerFactory
import com.android.wallpaper.picker.category.wrapper.WallpaperCategoryWrapper
import com.android.wallpaper.picker.common.preview.ui.binder.ThemePickerWorkspaceBinder
import com.android.wallpaper.picker.common.preview.ui.binder.ThemePickerWorkspaceCallbackBinder
import com.android.wallpaper.picker.common.preview.ui.binder.WorkspaceBinder
import com.android.wallpaper.picker.common.preview.ui.binder.WorkspaceCallbackBinder
import com.android.wallpaper.picker.customization.data.content.DefaultPromotionUtil
import com.android.wallpaper.picker.customization.data.content.PromotionUtil
import com.android.wallpaper.picker.customization.ui.binder.CustomizationOptionsBinder
import com.android.wallpaper.picker.customization.ui.binder.DefaultCustomizationOptionsBinder
import com.android.wallpaper.picker.customization.ui.binder.DefaultPackThemeSuggestedEntryBinder
import com.android.wallpaper.picker.customization.ui.binder.PackThemeSuggestedEntryBinder
import com.android.wallpaper.picker.customization.ui.binder.ToolbarBinder
import com.android.wallpaper.picker.customization.ui.util.CustomizationOptionUtil
import com.android.wallpaper.picker.di.modules.BackgroundDispatcher
import com.android.wallpaper.picker.di.modules.MainDispatcher
import com.android.wallpaper.picker.preview.ui.binder.ApplyWallpaperOptionsProvider
import com.android.wallpaper.picker.preview.ui.binder.DefaultApplyWallpaperOptionsProvider
import com.android.wallpaper.picker.preview.ui.util.DefaultImageEffectDialogUtil
import com.android.wallpaper.picker.preview.ui.util.ImageEffectDialogUtil
import com.android.wallpaper.picker.wallpapers.data.repository.DefaultRotationInitializerFactory
import com.android.wallpaper.picker.wallpapers.data.repository.RotationInitializerFactory
import com.android.wallpaper.settings.data.repository.SecureSettingsRepositoryImpl
import com.android.wallpaper.testing.FakeCategoryInteractor
import com.android.wallpaper.testing.FakeCuratedPhotosInteractorImpl
import com.android.wallpaper.testing.FakeDefaultRequester
import com.android.wallpaper.testing.FakeOnDeviceWallpapersInteractor
import com.android.wallpaper.testing.FakeThirdPartyCategoryInteractor
import com.android.wallpaper.testing.FakeWallpaperCategoryWrapper
import com.android.wallpaper.testing.FakeWallpaperModelConversionHelper
import com.android.wallpaper.testing.TestPartnerProvider
import com.android.wallpaper.util.DefaultWallpaperAnalysisHelper
import com.android.wallpaper.util.WallpaperAnalysisHelper
import com.android.wallpaper.util.WallpaperModelConversionHelper
import com.android.wallpaper.util.converter.DefaultWallpaperModelFactory
import com.android.wallpaper.util.converter.WallpaperModelFactory
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [ThemePickerAppModule::class])
abstract class ThemePickerTestModule {

    @Binds
    @Singleton
    abstract fun bindWallpaperAnalysisHelper(
        impl: DefaultWallpaperAnalysisHelper
    ): WallpaperAnalysisHelper

    @Binds
    @Singleton
    abstract fun bindClockPickerRepository(impl: ClockPickerRepositoryImpl): ClockPickerRepository

    @Binds
    @Singleton
    abstract fun bindColorPickerRepository(impl: FakeColorPickerRepository): ColorPickerRepository

    @Binds
    @Singleton
    abstract fun bindIconStyleRepository(impl: FakeIconStyleRepository): IconStyleRepository

    @Binds
    @Singleton
    abstract fun bindCustomizationInjector(impl: TestCustomizationInjector): CustomizationInjector

    @Binds
    @Singleton
    abstract fun bindPackThemeSuggestedEntryBinder(
        impl: DefaultPackThemeSuggestedEntryBinder
    ): PackThemeSuggestedEntryBinder

    @Binds
    @Singleton
    abstract fun bindCustomizationOptionsBinder(
        impl: DefaultCustomizationOptionsBinder
    ): CustomizationOptionsBinder

    @Binds
    @Singleton
    abstract fun bindCustomizationPreferences(
        impl: TestDefaultCustomizationPreferences
    ): CustomizationPreferences

    @Binds
    @Singleton
    abstract fun bindCustomizationOptionUtil(
        impl: ThemePickerCustomizationOptionUtil
    ): CustomizationOptionUtil

    @Binds
    @Singleton
    abstract fun bindEffectsController(impl: FakeEffectsController): EffectsController

    @Binds
    @Singleton
    abstract fun bindWallpaperCategoryWrapper(
        impl: FakeWallpaperCategoryWrapper
    ): WallpaperCategoryWrapper

    @Binds
    @Singleton
    abstract fun bindImageEffectDialogUtil(
        impl: DefaultImageEffectDialogUtil
    ): ImageEffectDialogUtil

    @Binds
    @Singleton
    abstract fun bindRotationInitializerFactory(
        impl: DefaultRotationInitializerFactory
    ): RotationInitializerFactory

    @Binds
    @Singleton
    abstract fun bindDirectSetWallpaperUtils(
        impl: DefaultDirectSetWallpaperUtils
    ): DirectSetWallpaperUtils

    @Binds
    @Singleton
    abstract fun bindIndividualPickerFactoryFragment(
        impl: DefaultIndividualPickerFactory
    ): IndividualPickerFactory

    @Binds
    @Singleton
    abstract fun bindCategoryInteractor(impl: FakeCategoryInteractor): CategoryInteractor

    @Binds
    @Singleton
    abstract fun bindCuratedPhotosInteractor(
        impl: FakeCuratedPhotosInteractorImpl
    ): CuratedPhotosInteractor

    @Binds @Singleton abstract fun bindInjector(impl: TestCustomizationInjector): Injector

    @Binds
    @Singleton
    abstract fun bindClockStyleViewUtil(impl: DefaultClockStyleViewUtil): ClockStyleViewUtil

    @Binds
    @Singleton
    abstract fun bindOnDeviceWallpapersInteractor(
        impl: FakeOnDeviceWallpapersInteractor
    ): OnDeviceWallpapersInteractor

    @Binds
    @Singleton
    abstract fun providePartnerProvider(impl: TestPartnerProvider): PartnerProvider

    @Binds @Singleton abstract fun bindRequester(impl: FakeDefaultRequester): Requester

    @Binds
    @Singleton
    abstract fun bindThemesUserEventLogger(impl: TestThemesUserEventLogger): ThemesUserEventLogger

    @Binds
    @Singleton
    abstract fun bindPackThemeInteractor(impl: DefaultPackThemeInteractor): PackThemeInteractor

    @Binds
    @Singleton
    abstract fun bindThirdPartyCategoryInteractor(
        impl: FakeThirdPartyCategoryInteractor
    ): ThirdPartyCategoryInteractor

    @Binds @Singleton abstract fun bindToolbarBinder(impl: ThemePickerToolbarBinder): ToolbarBinder

    @Binds @Singleton abstract fun bindUserEventLogger(impl: TestUserEventLogger): UserEventLogger

    @Binds
    @Singleton
    abstract fun bindWallpaperModelFactory(
        impl: DefaultWallpaperModelFactory
    ): WallpaperModelFactory

    @Binds
    @Singleton
    abstract fun bindWallpaperModelConversionHelper(
        impl: FakeWallpaperModelConversionHelper
    ): WallpaperModelConversionHelper

    @Binds
    @Singleton
    abstract fun bindWallpaperPreferences(
        impl: TestDefaultCustomizationPreferences
    ): WallpaperPreferences

    @Binds
    @Singleton
    abstract fun bindWorkspaceBinder(impl: ThemePickerWorkspaceBinder): WorkspaceBinder

    @Binds
    @Singleton
    abstract fun bindWorkspaceCallbackBinder(
        impl: ThemePickerWorkspaceCallbackBinder
    ): WorkspaceCallbackBinder

    @Binds
    @Singleton
    abstract fun bindApplyWallpaperOptionsProvider(
        impl: DefaultApplyWallpaperOptionsProvider
    ): ApplyWallpaperOptionsProvider

    @Binds
    @Singleton
    abstract fun bindThirdPartyLiveWallpaperModelFactory(
        impl: DefaultThirdPartyLiveWallpaperModelFactory
    ): ThirdPartyLiveWallpaperModelFactory

    @Binds @Singleton abstract fun bindPromotionUtil(impl: DefaultPromotionUtil): PromotionUtil

    companion object {

        @Provides
        @Singleton
        fun provideClockRegistry(
            @ApplicationContext context: Context,
            @MainDispatcher mainScope: CoroutineScope,
            @MainDispatcher mainDispatcher: CoroutineDispatcher,
            @BackgroundDispatcher bgDispatcher: CoroutineDispatcher,
        ): ClockRegistry {
            return ClockRegistryProvider(
                    context = context,
                    coroutineScope = mainScope,
                    mainDispatcher = mainDispatcher,
                    backgroundDispatcher = bgDispatcher,
                )
                .get()
        }

        @Provides
        @Singleton
        fun provideColorCustomizationManager(): ColorCustomizationManager {
            return ColorCustomizationManager.getInstance(
                ApplicationProvider.getApplicationContext(),
                OverlayManagerCompat(ApplicationProvider.getApplicationContext()),
            )
        }

        @Provides
        @Singleton
        fun provideCustomizationProviderClient(
            @ApplicationContext context: Context,
            @BackgroundDispatcher bgDispatcher: CoroutineDispatcher,
        ): CustomizationProviderClient {
            return CustomizationProviderClientImpl(context, bgDispatcher)
        }

        @Provides
        @Singleton
        fun provideFlags(): BaseFlags {
            return object : BaseFlags() {}
        }

        @Provides
        @Singleton
        fun provideSecureSettingsRepository(
            @ApplicationContext context: Context,
            @BackgroundDispatcher bgDispatcher: CoroutineDispatcher,
        ): SecureSettingsRepository {
            return SecureSettingsRepositoryImpl(context.contentResolver, bgDispatcher)
        }

        @Provides
        @Singleton
        fun provideColorProvider(@ApplicationContext context: Context): ColorProvider {
            return ColorProvider(
                context = context,
                resourcesApkProvider = FakeResourcesApkProvider(),
                monetEnabled = true,
            )
        }
    }
}
