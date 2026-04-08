package com.spotifeye.app.di;

import com.spotifeye.app.data.api.LrcLibApi;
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
public final class NetworkModule_ProvideLrcLibApiFactory implements Factory<LrcLibApi> {
  private final Provider<OkHttpClient> okHttpClientProvider;

  public NetworkModule_ProvideLrcLibApiFactory(Provider<OkHttpClient> okHttpClientProvider) {
    this.okHttpClientProvider = okHttpClientProvider;
  }

  @Override
  public LrcLibApi get() {
    return provideLrcLibApi(okHttpClientProvider.get());
  }

  public static NetworkModule_ProvideLrcLibApiFactory create(
      Provider<OkHttpClient> okHttpClientProvider) {
    return new NetworkModule_ProvideLrcLibApiFactory(okHttpClientProvider);
  }

  public static LrcLibApi provideLrcLibApi(OkHttpClient okHttpClient) {
    return Preconditions.checkNotNullFromProvides(NetworkModule.INSTANCE.provideLrcLibApi(okHttpClient));
  }
}
