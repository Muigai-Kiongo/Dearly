package tech.mkon.dearly.core.di

import android.content.Context
import tech.mkon.dearly.core.billing.pdf.PdfInvoiceEngine
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun providePdfInvoiceEngine(@ApplicationContext context: Context): PdfInvoiceEngine {
        return PdfInvoiceEngine(context)
    }
}
