package com.spotifeye.app.di;

import com.spotifeye.app.data.api.LyricaApi;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;
import okhttp3.OkHttpClient;

@ScopeMetadata("javax.inject.Singleton")
@QualifierMetadata("javax.inject.Named")
@DaggerGenerated
@Generated(
    value = "dagger.internal.codegen.ComponentProcessor",
    comments = "https://dagger.dev"
)
@SuppressWarnings({
    "unchecked",
    "rawtypes",
    "KotlinInternal",
    "KotlinInternalInJava",
    "cast"
})
public final class NetworkModule_ProvideLyricaApiFactory implements Factory<LyricaApi> {
  private final Provider<OkHttpClient> okHttpClientProvider;

  public NetworkModule_ProvideLyricaApiFactory(Provider<OkHttpClient> okHttpClientProvider) {
    this.okHttpClientProvider = okHttpClientProvider;
  }

  @Override
  public LyricaApi get() {
    return provideLyricaApi(okHttpClientProvider.get());
  }

  public static NetworkModule_ProvideLyricaApiFactory create(
      Provider<OkHttpClient> okHttpClientProvider) {
    return new NetworkModule_ProvideLyricaApiFactory(okHttpClientProvider);
  }

  public static LyricaApi provideLyricaApi(OkHttpClient okHttpClient) {
    return Preconditions.checkNotNullFromProvides(NetworkModule.INSTANCE.provideLyricaApi(okHttpClient));
  }
}
