package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.ShamsaDivider
import com.example.ui.theme.GoldShimmer

@Composable
fun BiographyScreen(
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding(),
            bottom = contentPadding.calculateBottomPadding() + 28.dp
        )
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.img_heydarbaba),
                    contentDescription = "منظره کوه حیدربابا در آذربایجان",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x4406181A), Color(0xEE081C1D))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_shahriar_portrait),
                        contentDescription = "تصویر استاد شهریار",
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .border(2.5.dp, GoldShimmer, CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "زندگی‌نامه استاد شهریار",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color(0xFFFFF8E8)
                        )
                        Text(
                            text = "سید محمدحسین بهجت تبریزی (۱۲۸۵–۱۳۶۷)",
                            style = MaterialTheme.typography.labelLarge,
                            color = GoldShimmer
                        )
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BioSectionCard(
                    title = "دوران کودکی و تحصیلات",
                    body = "سید محمدحسین بهجت تبریزی، متخلص به «شهریار»، در سال ۱۲۸۵ خورشیدی در تبریز چشم به جهان گشود و بخشی از کودکی خود را در روستای خوشکناب، در دامنه کوه حیدربابا گذراند. پس از فراگیری مقدمات ادب فارسی و عربی نزد پدر، به تهران رفت و در دارالفنون و سپس دانشکده پزشکی به تحصیل پرداخت. او در کنار شعر و ادب، به خوشنویسی و موسیقی اصیل ایرانی (سه‌تار) نیز تسلط و علاقه‌ای ژرف داشت."
                )

                BioSectionCard(
                    title = "تحول تخلص به «شهریار»",
                    body = "او در آغاز شاعری با تخلص «بهجت» شعر می‌سرود؛ اما بنا بر روایت مشهور خود، پس از تفأل به دیوان حافظ و روبه‌رو شدن با بیتی که واژه «شهریار» در آن آمده بود، تخلص جاودانه «شهریار» را برگزید و با این نام در تاریخ ادبیات ایران ماندگار شد."
                )

                BioSectionCard(
                    title = "آثار مهم و ماندگار",
                    body = "• دیوان اشعار فارسی (غزلیات، قصاید، مثنوی‌ها، قطعات و رباعیات)\n• منظومه «حیدربابایه سلام» (بخش اول و دوم به زبان ترکی آذری)\n• منظومه «سهندیم» و «تورکون دیلی»\n• اشعار مشهور: «آمدی جانم به قربانت ولی حالا چرا»، «علی ای همای رحمت»، «ای وای مادرم»، «از تو بگذشتم و بگذاشتمت با دگران» و «پیرم و گاهی دلم یاد جوانی می‌کند»."
                )

                ShamsaDivider()

                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "معرفی منظومه «حیدربابایه سلام»",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Image(
                            painter = painterResource(R.drawable.img_heydarbaba),
                            contentDescription = "کوه حیدربابا",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(RoundedCornerShape(14.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "«حیدربابایه سلام» (سلام بر حیدربابا) شاهکار بی‌بدیل استاد شهریار به زبان ترکی آذری است که نخستین بخش آن در سال ۱۳۳۲ منتشر شد و به بیش از ده‌ها زبان زنده دنیا ترجمه گردید. شاعر در این منظومه با لحنی صمیمی، تصویری و سرشار از نوستالژی، خاطرات کودکی، فرهنگ بومی، آیین‌ها و طبیعت سحرانگیز روستای خوشکناب را در گفت‌وگو با کوه حیدربابا به تصویر می‌کشد.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                BioSectionCard(
                    title = "سبک شعری و جایگاه ادبی",
                    body = "استاد شهریار پلی میان سنت کهن غزل فارسی (به‌ویژه مکتب حافظ و سعدی) و عاطفه شفاف و زلال زمانه معاصر بود. سادگی و صمیمیت زبان، موسیقی درونی چشمگیر، تسلط کم‌نظیر بر دو زبان فارسی و ترکی آذری و عمق احساس انسانی، او را به یکی از محبوب‌ترین شاعران سده اخیر تبدیل کرده است. ۲۷ شهریور، سالروز درگذشت او در سال ۱۳۶۷، در تقویم رسمی ایران به‌عنوان «روز شعر و ادب فارسی» و بزرگداشت استاد شهریار نام‌گذاری شده است."
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(R.drawable.img_poem_cover),
                            contentDescription = "نسخه خطی اشعار",
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "روز شعر و ادب فارسی",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "۲۷ شهریورماه — آرامگاه استاد در مقبرةالشعرای تبریز",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BioSectionCard(title: String, body: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
