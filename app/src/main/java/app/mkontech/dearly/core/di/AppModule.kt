package app.mkontech.dearly.core.di

import android.content.Context
import app.mkontech.dearly.core.billing.pdf.PdfInvoiceEngine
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
    fun providePdfInvoiceEngine(
        @ApplicationContext context: Context,
        branding: app.mkontech.dearly.core.billing.InvoiceBrandingRepository
    ): PdfInvoiceEngine {
        return PdfInvoiceEngine(context, branding)
    }
}
