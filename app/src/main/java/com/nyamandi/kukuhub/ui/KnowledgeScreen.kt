
    package com.nyamandi.kukuhub.ui

    import androidx.compose.foundation.background
    import androidx.compose.foundation.clickable
    import androidx.compose.foundation.layout.*
    import androidx.compose.foundation.lazy.LazyColumn
    import androidx.compose.foundation.lazy.LazyRow
    import androidx.compose.foundation.lazy.items
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.filled.Close
    import androidx.compose.material.icons.filled.Search
    import androidx.compose.material3.*
    import androidx.compose.runtime.*
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.draw.clip
    import androidx.compose.ui.layout.ContentScale
    import androidx.compose.ui.platform.LocalContext
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.unit.sp
    import androidx.lifecycle.compose.collectAsStateWithLifecycle
    import androidx.lifecycle.viewmodel.compose.viewModel
    import coil.compose.SubcomposeAsyncImage
    import coil.request.ImageRequest
    import com.nyamandi.kukuhub.model.KnowledgeArticle
    import com.nyamandi.kukuhub.viewmodel.KnowledgeViewModel

            @Composable
            fun KnowledgeScreen(
                viewModel: KnowledgeViewModel = viewModel(),
                onArticleClick: (String) -> Unit = {}
            ) {
                val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
                val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
                val articles by viewModel.categoryArticles.collectAsStateWithLifecycle()
                val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
                val categories = viewModel.categories

                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item { Spacer(modifier = Modifier.height(8.dp)) }

                    item {
                        Text(
                            text = "📚 Knowledge Hub",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = viewModel::setSearchQuery,
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Search diseases,Vaccine...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear")
                                    }
                                }
                            },
                            singleLine = true
                        )
                    }

                    if (searchQuery.isNotEmpty()) {
                        item {
                            Text(
                                text = "${articles.size} result(s) for \"$searchQuery\"",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(categories) { category ->
                                val isSelected = selectedCategory == category ||
                                        (category == "All" && selectedCategory == null)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { viewModel.setCategory(if (category == "All") null else category) },
                                    label = { Text(category) }
                                )
                            }
                        }
                    }

                    if (isLoading) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                    } else if (articles.isEmpty()) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("🔍", fontSize = 48.sp)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = if (searchQuery.isNotEmpty()) "No results for \"$searchQuery\"" else "No articles found",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (searchQuery.isNotEmpty()) {
                                        TextButton(onClick = { viewModel.setSearchQuery("") }) { Text("Clear search") }
                                    }
                                }
                            }
                        }
                    } else {
                        items(articles, key = { it.id }) { article ->
                            ArticleCard(article = article, onClick = { onArticleClick(article.id) })
                        }
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }

    @Composable
    fun ArticleCard(article: KnowledgeArticle, onClick: () -> Unit) {
        val context = LocalContext.current

        val categoryEmoji = when (article.category.lowercase()) {
            "diseases" -> "🦠"
            "vaccines" -> "💉"
            else -> "📚"
        }

        val categoryColor = when (article.category.lowercase()) {
            "diseases" -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
            "vaccines" -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
            else       -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        }

        Card(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column {

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                ) {
                    if (article.imageUrl.isNotEmpty()) {
                        SubcomposeAsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(article.imageUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = article.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                            loading = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(36.dp), strokeWidth = 2.dp)
                                }
                            },
                            error = {

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(categoryColor.first),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = categoryEmoji, fontSize = 64.sp)
                                }
                            }
                        )
                    } else {

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(categoryColor.first),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = categoryEmoji, fontSize = 64.sp)
                        }
                    }


                    Surface(
                        modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
                        color = categoryColor.first.copy(alpha = 0.95f),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = "$categoryEmoji ${article.category}",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = categoryColor.second
                        )
                    }
                }


                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = article.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = article.content,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                    if (article.symptoms.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.Top) {
                            Text(
                                text = "⚠️ Signs: ",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = article.symptoms,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                maxLines = 1
                            )
                        }
                    }
                    if (article.source.isNotEmpty()) {
                        Text(
                            text = "📎 ${article.source}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }
        }
    }
