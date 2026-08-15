package io.github.gerkiss.kontinue.demo.di

import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.PaginationConfig
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single

@Module
class PaginationModule {

    @Single
    fun providePagination(): Pagination = Pagination(
        config = PaginationConfig(
            defaultPageSize = 20,
            maxPageSize = 100
        )
    )
}