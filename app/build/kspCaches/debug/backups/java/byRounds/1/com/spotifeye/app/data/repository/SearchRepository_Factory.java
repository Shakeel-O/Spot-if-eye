package com.spotifeye.app.data.repository;

import com.spotifeye.app.data.api.SpotifyApi;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata("javax.inject.Singleton")
@QualifierMetadata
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
public final class SearchRepository_Factory implements Factory<SearchRepository> {
  private final Provider<SpotifyApi> spotifyApiProvider;

  public SearchRepository_Factory(Provider<SpotifyApi> spotifyApiProvider) {
    this.spotifyApiProvider = spotifyApiProvider;
  }

  @Override
  public SearchRepository get() {
    return newInstance(spotifyApiProvider.get());
  }

  public static SearchRepository_Factory create(Provider<SpotifyApi> spotifyApiProvider) {
    return new SearchRepository_Factory(spotifyApiProvider);
  }

  public static SearchRepository newInstance(SpotifyApi spotifyApi) {
    return new SearchRepository(spotifyApi);
  }
}
