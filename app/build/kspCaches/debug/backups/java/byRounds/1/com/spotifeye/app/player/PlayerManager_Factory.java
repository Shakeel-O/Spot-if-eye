package com.spotifeye.app.player;

import android.content.Context;
import com.spotifeye.app.data.api.SpotifyApi;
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
public final class PlayerManager_Factory implements Factory<PlayerManager> {
  private final Provider<Context> contextProvider;

  private final Provider<SpotifyApi> spotifyApiProvider;

  public PlayerManager_Factory(Provider<Context> contextProvider,
      Provider<SpotifyApi> spotifyApiProvider) {
    this.contextProvider = contextProvider;
    this.spotifyApiProvider = spotifyApiProvider;
  }

  @Override
  public PlayerManager get() {
    return newInstance(contextProvider.get(), spotifyApiProvider.get());
  }

  public static PlayerManager_Factory create(Provider<Context> contextProvider,
      Provider<SpotifyApi> spotifyApiProvider) {
    return new PlayerManager_Factory(contextProvider, spotifyApiProvider);
  }

  public static PlayerManager newInstance(Context context, SpotifyApi spotifyApi) {
    return new PlayerManager(context, spotifyApi);
  }
}
