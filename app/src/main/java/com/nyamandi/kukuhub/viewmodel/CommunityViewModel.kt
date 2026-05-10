package com.nyamandi.kukuhub.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.nyamandi.kukuhub.model.Post
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import android.content.Context
import android.net.Uri
import com.nyamandi.kukuhub.model.Comment
import com.nyamandi.kukuhub.repository.CloudinaryRepository
import kotlinx.coroutines.channels.awaitClose

class CommunityViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    val currentUserId: String
        get() = auth.currentUser?.uid ?: ""

    private val _posts = MutableStateFlow<List<Post>>(emptyList())
    val posts = _posts.asStateFlow()

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory = _selectedCategory.asStateFlow()

    private var cloudinaryRepository: CloudinaryRepository? = null

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    val categories = listOf("All", "Questions", "Tips", "Recipes", "General")

    val filteredPosts = combine(_posts, _selectedCategory) { posts, category ->
        if (category == null || category == "All") posts
        else posts.filter { it.category == category }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    init {
        loadPosts()
    }

    fun loadPosts() {
        viewModelScope.launch {
            _isLoading.value = true
            try {

                val snapshot = firestore.collection("posts")
                    .get()
                    .await()

                val postsList = snapshot.documents.mapNotNull { doc ->
                    try {
                        val post = doc.toObject(Post::class.java)?.copy(id = doc.id)
                        post
                    } catch (e: Exception) {
                        null
                    }
                }.sortedByDescending { it.timestamp }
                
                _posts.value = postsList
            } catch (e: Exception) {
                _posts.value = emptyList()
                _error.value = "Error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun setCategory(category: String?) {
        _selectedCategory.value = category
    }

    fun likePost(postId: String) {
        val uid = auth.currentUser?.uid ?: return

        val currentPosts = _posts.value
        val updatedPosts = currentPosts.map { post ->
            if (post.id == postId) {
                val isCurrentlyLiked = uid in post.likedBy
                val newLikedBy = if (isCurrentlyLiked) post.likedBy - uid else post.likedBy + uid
                val newLikeCount = if (isCurrentlyLiked) post.likes - 1 else post.likes + 1
                post.copy(likes = newLikeCount, likedBy = newLikedBy)
            } else {
                post
            }
        }
        _posts.value = updatedPosts

        viewModelScope.launch {
            try {
                val postRef = firestore.collection("posts").document(postId)

                firestore.runTransaction { transaction ->
                    val snapshot = transaction.get(postRef)
                    val serverLikedBy = snapshot.get("likedBy") as? List<String> ?: emptyList()
                    val serverLikes = snapshot.getLong("likes") ?: 0

                    if (uid in serverLikedBy) {
                        transaction.update(
                            postRef,
                            "likes", (serverLikes - 1).coerceAtLeast(0),
                            "likedBy", serverLikedBy - uid
                        )
                    } else {
                        transaction.update(
                            postRef,
                            "likes", serverLikes + 1,
                            "likedBy", serverLikedBy + uid
                        )
                    }
                }.await()

            } catch (e: Exception) {

                _posts.value = currentPosts
                _error.value = "Could not sync like with server."
            }
        }
    }

    fun initCloudinary(context: Context) {
        cloudinaryRepository = CloudinaryRepository(context)
    }

    fun addPostWithImage(content: String, category: String, imageUri: Uri?, context: Context) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val uid = auth.currentUser?.uid ?: return@launch
                val user = auth.currentUser
                val userName = user?.displayName ?: "Anonymous"
                val userPhotoUrl = user?.photoUrl?.toString() ?: ""

                var imageUrl = ""
                if (imageUri != null) {
                    if (cloudinaryRepository == null) initCloudinary(context)
                    val result = cloudinaryRepository!!.uploadImage(imageUri)
                    imageUrl = result.getOrElse {
                        _error.value = "Image upload failed: ${it.message}"
                        _isLoading.value = false
                        return@launch
                    }
                }

                val post = Post(
                    userId = uid,
                    userName = userName,
                    userPhotoUrl = userPhotoUrl,
                    content = content,
                    category = category,
                    imageUrl = imageUrl
                )

                firestore.collection("posts").add(post).await()
                loadPosts()
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun addPost(content: String, category: String, imageUrl: String = "") {
        viewModelScope.launch {
            try {
                val uid = auth.currentUser?.uid ?: return@launch
                val user = auth.currentUser
                val userName = user?.displayName ?: "Anonymous"
                val userPhotoUrl = user?.photoUrl?.toString() ?: ""

                val post = Post(
                    userId = uid,
                    userName = userName,
                    userPhotoUrl = userPhotoUrl,
                    content = content,
                    category = category,
                    imageUrl = imageUrl
                )

                firestore.collection("posts").add(post).await()
                loadPosts()
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }

    fun clearError() {
        _error.value = null
    }

    fun getComments(postId: String): Flow<List<Comment>> = callbackFlow {
        val listener = firestore.collection("posts").document(postId)
            .collection("comments")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val commentsList = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(Comment::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                trySend(commentsList)
            }
        awaitClose { listener.remove() }
    }

    fun addComment(postId: String, content: String) {
        viewModelScope.launch {
            try {
                val user = auth.currentUser ?: return@launch
                val comment = Comment(
                    postId = postId,
                    userId = user.uid,
                    userName = user.displayName ?: "Anonymous",
                    userPhotoUrl = user.photoUrl?.toString() ?: "",
                    content = content
                )

                val postRef = firestore.collection("posts").document(postId)
                firestore.runTransaction { transaction ->
                    val snapshot = transaction.get(postRef)
                    val currentComments = snapshot.getLong("comments") ?: 0
                    
                    transaction.update(postRef, "comments", currentComments + 1)
                    transaction.set(postRef.collection("comments").document(), comment)
                }.await()
            } catch (e: Exception) {
                _error.value = "Failed to add comment: ${e.message}"
            }
        }
    }
}