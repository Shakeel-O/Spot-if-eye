package com.spotifeye.app.ui.main;

import com.spotifeye.app.data.repository.LyricsRepository;
import com.spotifeye.app.data.repository.SearchRepository;
import com.spotifeye.app.player.PlayerManager;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata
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
public final class MainViewModel_Factory implements Factory<MainViewModel> {
  private final Provider<SearchRepository> searchRepositoryProvider;

  private final Provider<LyricsRepository> lyricsRepositoryProvider;

  private final Provider<PlayerManager> playerManagerProvider;

  public MainViewModel_Factory(Provider<SearchRepository> searchRepositoryProvider,
      Provider<LyricsRepository> lyricsRepositoryProvider,
      Provider<PlayerManager> playerManagerProvider) {
    this.searchRepositoryProvider = searchRepositoryProvider;
    this.lyricsRepositoryProvider = lyricsRepositoryProvider;
    this.playerManagerProvider = playerManagerProvider;
  }

  @Override
  public MainViewModel get() {
    return newInstance(searchRepositoryProvider.get(), lyricsRepositoryProvider.get(), playerManagerProvider.get());
  }

  public static MainViewModel_Factory create(Provider<SearchRepository> searchRepositoryProvider,
      Provider<LyricsRepository> lyricsRepositoryProvider,
      Provider<PlayerManager> playerManagerProvider) {
    return new MainViewModel_Factory(searchRepositoryProvider, lyricsRepositoryProvider, playerManagerProvider);
  }

  public static MainViewModel newInstance(SearchRepository searchRepository,
      LyricsRepository lyricsRepository, PlayerManager playerManager) {
    return new MainViewModel(searchRepository, lyricsRepository, playerManager);
  }
}
