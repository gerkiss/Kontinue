package me.gkiss01.pagination.demo.di

import me.gkiss01.pagination.core.Pagination
import me.gkiss01.pagination.core.PaginationConfig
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