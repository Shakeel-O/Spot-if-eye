package com.spotifeye.app.data.repository;

import com.spotifeye.app.data.api.LrcLibApi;
import com.spotifeye.app.data.api.LyricaApi;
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
public final class LyricsRepository_Factory implements Factory<LyricsRepository> {
  private final Provider<LrcLibApi> lrcLibApiProvider;

  private final Provider<LyricaApi> lyricaApiProvider;

  public LyricsRepository_Factory(Provider<LrcLibApi> lrcLibApiProvider,
      Provider<LyricaApi> lyricaApiProvider) {
    this.lrcLibApiProvider = lrcLibApiProvider;
    this.lyricaApiProvider = lyricaApiProvider;
  }

  @Override
  public LyricsRepository get() {
    return newInstance(lrcLibApiProvider.get(), lyricaApiProvider.get());
  }

  public static LyricsRepository_Factory create(Provider<LrcLibApi> lrcLibApiProvider,
      Provider<LyricaApi> lyricaApiProvider) {
    return new LyricsRepository_Factory(lrcLibApiProvider, lyricaApiProvider);
  }

  public static LyricsRepository newInstance(LrcLibApi lrcLibApi, LyricaApi lyricaApi) {
    return new LyricsRepository(lrcLibApi, lyricaApi);
  }
}
