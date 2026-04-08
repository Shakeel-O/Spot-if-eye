package com.spotifeye.app.auth;

import android.content.Context;
import com.spotifeye.app.data.api.SpotifyAuthApi;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata("javax.inject.Singleton")
@QualifierMetadata("dagger.hilt.android.qualifiers.ApplicationContext")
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
public final class AuthManager_Factory implements Factory<AuthManager> {
  private final Provider<Context> contextProvider;

  private final Provider<SpotifyAuthApi> authApiProvider;

  public AuthManager_Factory(Provider<Context> contextProvider,
      Provider<SpotifyAuthApi> authApiProvider) {
    this.contextProvider = contextProvider;
    this.authApiProvider = authApiProvider;
  }

  @Override
  public AuthManager get() {
    return newInstance(contextProvider.get(), authApiProvider.get());
  }

  public static AuthManager_Factory create(Provider<Context> contextProvider,
      Provider<SpotifyAuthApi> authApiProvider) {
    return new AuthManager_Factory(contextProvider, authApiProvider);
  }

  public static AuthManager newInstance(Context context, SpotifyAuthApi authApi) {
    return new AuthManager(context, authApi);
  }
}
