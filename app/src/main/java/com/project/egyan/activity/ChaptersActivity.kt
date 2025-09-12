package com.project.egyan.activity

import android.app.ProgressDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.Gravity
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ShareCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.documentfile.provider.DocumentFile
import androidx.recyclerview.widget.LinearLayoutManager
import com.androidnetworking.AndroidNetworking
import com.androidnetworking.common.Priority
import com.androidnetworking.error.ANError
import com.androidnetworking.interfaces.JSONObjectRequestListener
import com.project.egyan.R
import com.project.egyan.adapters.ChaptersAdapter
import com.project.egyan.databinding.ActivityChaptersBinding
import com.project.egyan.models.ChaptersModel
import com.project.egyan.utils.Loading
import com.project.egyan.utils.SharedPrefsManager
import com.project.egyan.utils.Utils
import com.project.egyan.utils.Variables
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.tonyodev.fetch2.Download
import com.tonyodev.fetch2.FetchListener
import com.tonyodev.fetch2.NetworkType
import com.tonyodev.fetch2.Request
import com.tonyodev.fetch2core.DownloadBlock
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.*
import com.project.egyan.ApplicationClass.Companion.fetch
import com.project.egyan.utils.Utils.*
import com.project.egyan.utils.Variables.FILE_SAVE_REQUEST_CODE
import com.project.egyan.utils.Variables.TAG
import com.skydoves.powermenu.MenuAnimation
import com.skydoves.powermenu.PowerMenu
import com.skydoves.powermenu.PowerMenuItem
import com.tonyodev.fetch2.Error

class ChaptersActivity() : AppCompatActivity(), ChaptersAdapter.OnItemClickListener {

    lateinit var binding: ActivityChaptersBinding
    var dataList: ArrayList<ChaptersModel>? = null
    var alert: Loading? = null
    var title: String? = null
    var category: String? = null
    var chaptersAdapter: ChaptersAdapter? = null
    var searchThread: Thread? = null
    private val PermissionsCode = 1
    var dialog: ProgressDialog? = null
    var filesToDelete: List<String>? = null
    var fetchListener: FetchListener? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityChaptersBinding.inflate(
            layoutInflater
        )
        setContentView(binding.root)

        try {
            title = intent.getStringExtra("title")
            category = intent.getStringExtra("category")
            binding.titleText.text = title
        } catch (e: Exception) {
            Toast.makeText(this, "Some Error Occurred, Please Try Again.", Toast.LENGTH_SHORT)
                .show()
        }

        dataList = ArrayList()

        filesToDelete = ArrayList()
        alert = Loading()

        Utils.loadBannerAd(this, binding.bannerContainer)

        chaptersAdapter = ChaptersAdapter(this@ChaptersActivity, dataList, this@ChaptersActivity)
        binding.booksRecyclerView.layoutManager = LinearLayoutManager(this@ChaptersActivity)
        binding.booksRecyclerView.adapter = chaptersAdapter
        binding.searchBar.visibility = View.GONE
        binding.searchIcon.setOnClickListener(View.OnClickListener {
            binding.searchBar.visibility = View.VISIBLE
        })
        binding.closeSearchIcon.setOnClickListener {
            binding.searchBar.visibility = View.GONE
            resetSearch()
        }
        binding.backBtn.setOnClickListener { onBackPressed() }
        binding.searchET.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(charSequence: CharSequence, i: Int, i1: Int, i2: Int) {}
            override fun onTextChanged(charSequence: CharSequence, i: Int, i1: Int, i2: Int) {
                searchChapter(charSequence.toString())
            }

            override fun afterTextChanged(editable: Editable) {}
        })
        dialog = ProgressDialog(this@ChaptersActivity)
        dialog!!.setProgressStyle(ProgressDialog.STYLE_SPINNER)
        dialog!!.setMessage("Preparing File...")
        dialog!!.setCanceledOnTouchOutside(false)
        dialog!!.setCancelable(true)

        getChapterData()
    }

    private fun getChapterData() {
        AndroidNetworking.get(Variables.AIRTABLE_CHAPTERS_TABLE_URL)
            .addHeaders("Authorization", "Bearer " + Variables.API_KEY)
            .setTag("GetChapterData")
            .setPriority(Priority.LOW)
            .build()
            .getAsJSONObject(object : JSONObjectRequestListener {
                override fun onResponse(response: JSONObject?) {
                    Log.d(Variables.TAG, "onResponse: $response")
                    if (response != null) {
                        val records: JSONArray = response.getJSONArray("records")
                        for (i in 0 until records.length()) {
                            val fields = records.getJSONObject(i).getJSONObject("fields")
                            if (fields.length() > 0) {
                                if (fields.getString("Book")
                                        .equals(title) && fields.getString("Category")
                                        .equals(category)
                                ) {
                                    val model = ChaptersModel()
                                    try {
                                        model.book = fields.getString("Book")
                                    } catch (e: Exception) {
                                        Log.d(Variables.TAG, "onResponse: $e")
                                    }
                                    try {
                                        model.category = fields.getString("Category")
                                    } catch (e: Exception) {
                                        Log.d(Variables.TAG, "onResponse: $e")
                                    }
                                    try {
                                        model.chapterTitle = fields.getString("Title")
                                    } catch (e: Exception) {
                                        Log.d(Variables.TAG, "onResponse: $e")
                                    }
                                    try {
                                        model.pdf = fields.getString("Pdf")
                                    } catch (e: Exception) {
                                        Log.d(Variables.TAG, "onResponse: $e")
                                    }
                                    dataList!!.add(model)
                                }
                            }
                            dataList!!.reverse()
                        }

                        if (dataList?.size!! > 0) {
                            binding.booksRecyclerView.visibility = View.VISIBLE
                            binding.loading.visibility = View.GONE
                            binding.nothingFoundTxt.visibility = View.GONE
                            chaptersAdapter!!.SHOW_SHIMMER = false
                            chaptersAdapter!!.notifyDataSetChanged()
                        } else {
                            binding.booksRecyclerView.visibility = View.GONE
                            binding.loading.visibility = View.GONE
                            binding.nothingFoundTxt.visibility = View.VISIBLE
                        }
                    } else {
                        binding.booksRecyclerView.visibility = View.GONE
                        binding.loading.visibility = View.GONE
                        binding.nothingFoundTxt.visibility = View.VISIBLE
                    }
                }

                override fun onError(anError: ANError?) {
                    Log.d(Variables.TAG, "onError: ${anError?.message}")
                    binding.booksRecyclerView.visibility = View.GONE
                    binding.loading.visibility = View.GONE
                    binding.nothingFoundTxt.visibility = View.VISIBLE
                }

            })
    }

    fun searchChapter(text: String) {
        if (text.trim { it <= ' ' }.isEmpty()) {
            return
        }
        searchThread = Thread {
            val searchList = ArrayList<ChaptersModel>()
            for (model: ChaptersModel in dataList!!) {
                if (model.chapterTitle.lowercase().contains(text.lowercase())) {
                    searchList.add(model)
                }
            }
            runOnUiThread {
                if (searchList.size == 0) {
                    binding.nothingFoundTxt.visibility = View.VISIBLE
                    binding.booksRecyclerView.visibility = View.GONE
                } else {
                    binding.nothingFoundTxt.visibility = View.GONE
                    binding.booksRecyclerView.visibility = View.VISIBLE
                }
                chaptersAdapter!!.filterList(searchList)
            }
            searchThread!!.interrupt()
        }
        searchThread!!.start()
    }

    private fun resetSearch() {
        if (searchThread != null) {
            if (searchThread!!.isAlive) {
                searchThread!!.interrupt()
            }
        }
        chaptersAdapter!!.filterList(dataList)
    }

    override fun onDestroy() {
        super.onDestroy()
        var file1: File
        for (path: String? in filesToDelete!!) {
            file1 = File(path!!)
            if (file1.exists()) {
                file1.delete()
            }
        }
    }

    override fun onBackPressed() {
        if (binding.searchBar.visibility == View.VISIBLE) {
            binding.closeSearchIcon.callOnClick()
        } else {
            super.onBackPressed()
            finish()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PermissionsCode) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Permissions Granted Now Try Again.", Toast.LENGTH_SHORT)
                    .show()
            } else {
                Toast.makeText(this, "Permissions Are Required.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    var downloadId = 0
    override fun onItemClicked(chaptersModel: ChaptersModel) {
        val intent = Intent(this@ChaptersActivity, PDFActivity::class.java)
        intent.putExtra("chapter", chaptersModel.chapterTitle)
        intent.putExtra("pdf", chaptersModel.pdf)
        startActivity(intent)
    }

    override fun onShareClicked(chaptersModel: ChaptersModel) {}

    override fun onDownloadClicked(chaptersModel: ChaptersModel) {}

    override fun onPdfClicked(chaptersModel: ChaptersModel) {
        Log.d(TAG, "onPdfClicked: " + chaptersModel.pdf)
        val intent = Intent(this@ChaptersActivity, PDFActivity::class.java)
        intent.putExtra("chapter", chaptersModel.chapterTitle)
        intent.putExtra("pdf", chaptersModel.pdf)
        startActivity(intent)
    }

    override fun menuBtnClicked(chaptersModel: ChaptersModel, view: View) {
        val powerMenu = PowerMenu.Builder(this@ChaptersActivity)
            .addItem(PowerMenuItem("Bookmark", false))
            .addItem(PowerMenuItem("Share", false))
            .addItem(PowerMenuItem("Download", false))
            .setAnimation(MenuAnimation.ELASTIC_CENTER) // Animation start point (TOP | RIGHT).
            .setMenuRadius(8f) // sets the corner radius.
            .setMenuShadow(8f)  // sets the shadow.
            .setTextColor(ContextCompat.getColor(this@ChaptersActivity, R.color.white))
            .setTextGravity(Gravity.CENTER)
            .setTextTypeface(ResourcesCompat.getFont(this@ChaptersActivity, R.font.main_font)!!)
            .setTextSize(16)
            .setSelectedTextColor(Color.WHITE)
            .setDividerHeight(2)
            .setMenuColor(Color.WHITE)
            .setMenuColor(ContextCompat.getColor(this@ChaptersActivity, R.color.gradientStartColor))
            .setSelectedMenuColor(ContextCompat.getColor(this@ChaptersActivity, R.color.white))
            .setAutoDismiss(true)
            .setOnMenuItemClickListener { position, item ->
                Utils.showInterstitialAdWithLoading(this@ChaptersActivity,
                    object : InterstitialAdsCallback {
                        override fun onAdLoaded() {

                        }

                        override fun onAdDismissed(failedToLoad: Boolean) {
                            when (position) {
                                0 -> {
                                    addToBookmarks(chaptersModel)
                                }
                                1 -> {
                                    shareFile(chaptersModel.pdf)
                                }
                                2 -> {
                                    if (Utils.getFolderUri(this@ChaptersActivity).trim()
                                            .isEmpty()
                                    ) {
                                        Utils.openDocumentTree(
                                            this@ChaptersActivity,
                                            Variables.FILE_SAVE_REQUEST_CODE
                                        )
                                    } else {
                                        saveFile(
                                            Uri.parse(Utils.getFolderUri(this@ChaptersActivity)),
                                            chaptersModel.pdf
                                        )
                                    }
                                }
                            }
                        }

                    })
            }
            .build()

        powerMenu.showAtCenter(view)
    }

    private fun addToBookmarks(chaptersModel: ChaptersModel) {
        alert!!.showDialog(this@ChaptersActivity)
        val gson = Gson()
        val oldBookmarks = SharedPrefsManager.getBookmark(this@ChaptersActivity)
        Log.d(TAG, "BOOKMARKS JSON $oldBookmarks")
        val type = object : TypeToken<List<ChaptersModel?>?>() {}.type
        var bookmarksList: ArrayList<ChaptersModel>? = null
        if (oldBookmarks != null) {
            bookmarksList = gson.fromJson(oldBookmarks, type)
        }
        if (bookmarksList == null) {
            bookmarksList = ArrayList()
        }
        var contains = false
        for (model: ChaptersModel in bookmarksList) {
            if (((model.chapterTitle == chaptersModel.chapterTitle) && (model.pdf == chaptersModel.pdf))) {
                contains = true
                break
            }
        }
        if (!contains) {
            bookmarksList.add(chaptersModel)
            val json = gson.toJson(bookmarksList)
            SharedPrefsManager.setBookmark(this@ChaptersActivity, json)
            Toast.makeText(this, "Bookmark Added Successfully", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Bookmark Already Added.", Toast.LENGTH_SHORT).show()
        }
        alert!!.dismiss()
    }

    fun shareFile(url: String?) {
        dialog!!.show()
        dialog!!.isIndeterminate = true
        val file: File = File(externalCacheDir, "book.pdf")

        if (file.exists()) {
            file.delete()
        }
        val request = Request(url!!, file.path)
        request.priority = com.tonyodev.fetch2.Priority.HIGH
        request.networkType = NetworkType.ALL
        fetchListener = object : FetchListener {
            override fun onWaitingNetwork(download: Download) {}
            override fun onResumed(download: Download) {}
            override fun onStarted(
                download: Download,
                downloadBlocks: List<DownloadBlock>,
                totalBlocks: Int
            ) {
                Log.d(TAG, "onStarted: ")
            }

            override fun onRemoved(download: Download) {}
            override fun onQueued(download: Download, b: Boolean) {}
            override fun onProgress(download: Download, l: Long, l1: Long) {
                dialog!!.progress = download.progress
                dialog!!.max = l.toInt()
            }

            override fun onPaused(download: Download) {
                dialog!!.isIndeterminate = true
            }

            override fun onError(download: Download, error: Error, throwable: Throwable?) {
                Log.d(TAG, "onError: " + error.httpResponse + " " + throwable)
                dialog!!.dismiss()
                Toast.makeText(
                    this@ChaptersActivity,
                    "Failed To Prepare File To Share.",
                    Toast.LENGTH_SHORT
                ).show()
                fetchListener?.apply {
                    fetch?.removeListener(this)
                }
            }

            override fun onDownloadBlockUpdated(
                download: Download,
                downloadBlock: DownloadBlock,
                i: Int
            ) {
            }

            override fun onDeleted(download: Download) {}
            override fun onCompleted(download: Download) {
                Log.d(TAG, "onCompleted: " + download.file)
                val fileUri = FileProvider.getUriForFile(
                    this@ChaptersActivity,
                    applicationContext.packageName + ".provider",
                    File(download.file)
                )
                val shareIntent = ShareCompat.IntentBuilder.from(this@ChaptersActivity)
                    .setStream(fileUri) // uri from FileProvider
                    .intent
                    .setAction(Intent.ACTION_SEND) //Change if needed
                    .setData(fileUri)
                    .setType("text/plain")
                    .putExtra(Intent.EXTRA_SUBJECT, getString(R.string.app_name))
                    .putExtra(
                        Intent.EXTRA_TEXT,
                        "Shared Via " + getString(R.string.app_name) + " App, Link : https://play.google.com/store/apps/details?id=" + packageName
                    )
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                startActivity(shareIntent)
                dialog!!.dismiss()
                fetchListener?.apply {
                    fetch?.removeListener(this)
                }
            }

            override fun onCancelled(download: Download) {
                dialog!!.cancel()
                dialog!!.dismiss()
                fetchListener?.apply {
                    fetch?.removeListener(this)
                }
            }

            override fun onAdded(download: Download) {}
        }
        fetchListener?.apply {
            fetch?.addListener(this)
        }
        fetch!!.enqueue(request, { updatedRequest ->
            dialog!!.setOnCancelListener { fetch!!.cancel(downloadId) }
            dialog!!.isIndeterminate = false
        }) { error ->
            dialog!!.dismiss()
            Toast.makeText(
                this@ChaptersActivity,
                "Failed To Prepare File To Share.",
                Toast.LENGTH_SHORT
            ).show()
        }
        downloadId = request.id
    }

    fun saveFile(dirUri: Uri, url: String) {
        val dir = DocumentFile.fromTreeUri(this, dirUri)
        if (dir == null || !dir.exists()) {
            Log.d(TAG, "No Dir")
            Utils.releasePermissions(this@ChaptersActivity, dirUri)
            Toast.makeText(
                this,
                "This Folder Is Deleted, please choose another!",
                Toast.LENGTH_SHORT
            ).show()
            Utils.openDocumentTree(this@ChaptersActivity, FILE_SAVE_REQUEST_CODE)
        } else {
            val file = dir.createFile("*/*", System.currentTimeMillis().toString() + ".pdf")
            if (file != null && file.canWrite()) {
                Log.d(TAG, "file.uri = " + file.uri.toString())
                downloadFile(file.uri, url)
            } else {
                Log.d(TAG, "no file or cannot write")
                Toast.makeText(this, "No file or cannot write!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun downloadFile(fileUri: Uri, url: String) {
        dialog!!.show()
        dialog!!.isIndeterminate = true
        val request = Request(url, fileUri)
        request.priority = com.tonyodev.fetch2.Priority.HIGH
        request.networkType = NetworkType.ALL
        fetchListener = object : FetchListener {
            override fun onWaitingNetwork(download: Download) {}
            override fun onResumed(download: Download) {}
            override fun onStarted(
                download: Download,
                downloadBlocks: List<DownloadBlock>,
                totalBlocks: Int
            ) {

            }

            override fun onRemoved(download: Download) {}
            override fun onQueued(download: Download, b: Boolean) {}
            override fun onProgress(download: Download, l: Long, l1: Long) {
                dialog!!.progress = download.progress as Int
                dialog!!.max = l.toInt()
            }

            override fun onPaused(download: Download) {
                dialog!!.isIndeterminate = true
            }

            override fun onError(
                download: Download,
                error: com.tonyodev.fetch2.Error,
                throwable: Throwable?
            ) {
                Log.d(TAG, "onError: " + error.httpResponse.toString() + " " + throwable)
                dialog!!.dismiss()
                Toast.makeText(
                    this@ChaptersActivity,
                    "Failed To Prepare File To Download.",
                    Toast.LENGTH_SHORT
                ).show()
                fetchListener?.apply {
                    fetch?.removeListener(this)
                }
            }

            override fun onDownloadBlockUpdated(
                download: Download,
                downloadBlock: DownloadBlock,
                i: Int
            ) {
            }

            override fun onDeleted(download: Download) {}
            override fun onCompleted(download: Download) {
                Log.d(TAG, "onCompleted: " + download.file)
                dialog!!.dismiss()
                Toast.makeText(
                    this@ChaptersActivity,
                    "File Saved Successfully.",
                    Toast.LENGTH_SHORT
                ).show()
                fetchListener?.apply {
                    fetch?.removeListener(this)
                }
            }

            override fun onCancelled(download: Download) {
                dialog!!.cancel()
                dialog!!.dismiss()
                fetchListener?.apply {
                    fetch?.removeListener(this)
                }
            }

            override fun onAdded(download: Download) {}
        }
        fetchListener?.apply {
            fetch?.addListener(this)
        }
        fetch?.enqueue(request, { updatedRequest ->
            dialog!!.setOnCancelListener { fetch?.cancel(downloadId) }
            dialog!!.isIndeterminate = false
        }) { error ->
            dialog!!.dismiss()
            Toast.makeText(
                this@ChaptersActivity,
                "Failed To Prepare File To Download.",
                Toast.LENGTH_SHORT
            ).show()
        }
        downloadId = request.id
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode == RESULT_OK && requestCode == FILE_SAVE_REQUEST_CODE) {
            if (data != null) {
                val treeUri = data.data
                if (treeUri != null) {
                    Log.d(TAG, "got uri: $treeUri")
                    if (Uri.decode(treeUri.toString()).endsWith(":")) {
                        Toast.makeText(
                            this,
                            "Cannot use root folder! Please Select Another Folder",
                            Toast.LENGTH_SHORT
                        ).show()
                        openDocumentTree(this@ChaptersActivity, FILE_SAVE_REQUEST_CODE)
                        return
                    }
                    val takeFlags =
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    contentResolver.takePersistableUriPermission(treeUri, takeFlags)
                    setFolderUri(this@ChaptersActivity, treeUri.toString())
                }
            }
        }
    }

}