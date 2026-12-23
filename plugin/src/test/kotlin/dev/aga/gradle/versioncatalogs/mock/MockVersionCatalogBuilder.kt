package dev.aga.gradle.versioncatalogs.mock

import java.util.function.Supplier
import org.gradle.api.internal.artifacts.DependencyResolutionServices
import org.gradle.api.internal.catalog.DefaultVersionCatalogBuilder
import org.gradle.api.problems.internal.ProblemsInternal
import org.gradle.testfixtures.ProjectBuilder
import org.mockito.Mockito.RETURNS_DEEP_STUBS
import org.mockito.kotlin.mock

class MockVersionCatalogBuilder(name: String) :
  DefaultVersionCatalogBuilder(
    name,
    MockInterner(),
    MockInterner(),
    ProjectBuilder.builder().build().objects,
    mock<Supplier<DependencyResolutionServices>>(),
  ) {
  // Deep stubs are needed because the constructor walks
  // problemsService.groups.dependencies.declaration (Gradle 9.9+)
  override fun getProblemsService(): ProblemsInternal {
    return mock(defaultAnswer = RETURNS_DEEP_STUBS)
  }
}
