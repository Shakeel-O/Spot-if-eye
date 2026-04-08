package com.spotifeye.app.di;

import com.spotifeye.app.data.api.SpotifyAuthApi;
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
public final class NetworkModule_ProvideSpotifyAuthApiFactory implements Factory<SpotifyAuthApi> {
  private final Provider<OkHttpClient> okHttpClientProvider;

  public NetworkModule_ProvideSpotifyAuthApiFactory(Provider<OkHttpClient> okHttpClientProvider) {
    this.okHttpClientProvider = okHttpClientProvider;
  }

  @Override
  public SpotifyAuthApi get() {
    return provideSpotifyAuthApi(okHttpClientProvider.get());
  }

  public static NetworkModule_ProvideSpotifyAuthApiFactory create(
      Provider<OkHttpClient> okHttpClientProvider) {
    return new NetworkModule_ProvideSpotifyAuthApiFactory(okHttpClientProvider);
  }

  public static SpotifyAuthApi provideSpotifyAuthApi(OkHttpClient okHttpClient) {
    return Preconditions.checkNotNullFromProvides(NetworkModule.INSTANCE.provideSpotifyAuthApi(okHttpClient));
  }
}
