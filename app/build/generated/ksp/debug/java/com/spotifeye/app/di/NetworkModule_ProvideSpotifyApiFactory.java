package com.spotifeye.app.di;

import com.spotifeye.app.data.api.SpotifyApi;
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
public final class NetworkModule_ProvideSpotifyApiFactory implements Factory<SpotifyApi> {
  private final Provider<OkHttpClient> okHttpClientProvider;

  public NetworkModule_ProvideSpotifyApiFactory(Provider<OkHttpClient> okHttpClientProvider) {
    this.okHttpClientProvider = okHttpClientProvider;
  }

  @Override
  public SpotifyApi get() {
    return provideSpotifyApi(okHttpClientProvider.get());
  }

  public static NetworkModule_ProvideSpotifyApiFactory create(
      Provider<OkHttpClient> okHttpClientProvider) {
    return new NetworkModule_ProvideSpotifyApiFactory(okHttpClientProvider);
  }

  public static SpotifyApi provideSpotifyApi(OkHttpClient okHttpClient) {
    return Preconditions.checkNotNullFromProvides(NetworkModule.INSTANCE.provideSpotifyApi(okHttpClient));
  }
}
