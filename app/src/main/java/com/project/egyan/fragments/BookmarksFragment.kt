package com.project.egyan.fragments

import android.app.ProgressDialog
import com.project.egyan.activity.MainActivity.BookSearched
import com.project.egyan.adapters.ChaptersAdapter
import com.project.egyan.models.ChaptersModel
import com.project.egyan.utils.Loading
import android.view.LayoutInflater
import android.view.ViewGroup
import android.os.Bundle
import com.google.gson.Gson
import com.project.egyan.utils.SharedPrefsManager
import com.google.gson.reflect.TypeToken
import androidx.recyclerview.widget.LinearLayoutManager
import android.content.pm.PackageManager
import android.widget.Toast
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.util.Log
import android.view.Gravity
import android.view.View
import androidx.core.app.ShareCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.documentfile.provider.DocumentFile
import androidx.fragment.app.Fragment
import com.project.egyan.ApplicationClass
import com.project.egyan.activity.PDFActivity
import com.project.egyan.R
import com.project.egyan.databinding.FragmentBookmarksBinding
import com.project.egyan.utils.Utils
import com.project.egyan.utils.Variables
import com.skydoves.powermenu.MenuAnimation
import com.skydoves.powermenu.PowerMenu
import com.skydoves.powermenu.PowerMenuItem
import com.tonyodev.fetch2.*
import com.tonyodev.fetch2core.DownloadBlock
import java.io.File
import java.util.ArrayList

class BookmarksFragment() : Fragment(), BookSearched, ChaptersAdapter.OnItemClickListener {

    var binding: FragmentBookmarksBinding? = null
    var searchThread: Thread? = null
    var chaptersList: ArrayList<ChaptersModel>? = null
    var alert: Loading? = null
    var chaptersAdapter: ChaptersAdapter? = null
    private val PermissionsCode = 1
    var dialog: ProgressDialog? = null
    var filesToDelete: List<String>? = null
    var fetchListener: FetchListener? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentBookmarksBinding.inflate(layoutInflater)
        return binding!!.root
    }

    override fun onResume() {
        super.onResume()
        if (chaptersList != null && !chaptersList!!.isEmpty()) {
            chaptersList!!.clear()
        }
        val gson = Gson()
        val oldBookmarks = SharedPrefsManager.getBookmark(activity)
        Log.d(TAG, "BOOKMARKS JSON $oldBookmarks")
        val type = object : TypeToken<List<ChaptersModel?>?>() {}.type
        chaptersList = gson.fromJson(oldBookmarks, type)
        if (chaptersList == null) {
            binding!!.noChapterTxt.visibility = View.VISIBLE
            return
        } else {
            binding!!.noChapterTxt.visibility = View.GONE
        }
        chaptersAdapter = ChaptersAdapter(activity, chaptersList, this)
        binding!!.booksRecyclerView.layoutManager = LinearLayoutManager(activity)
        binding!!.booksRecyclerView.adapter = chaptersAdapter
        chaptersAdapter!!.SHOW_SHIMMER = false
        chaptersAdapter!!.notifyDataSetChanged()
        if (chaptersList!!.size == 0) {
            binding!!.noChapterTxt.visibility = View.VISIBLE
        } else {
            binding!!.noChapterTxt.visibility = View.GONE
        }
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)
        filesToDelete = ArrayList()
        chaptersList = ArrayList()
        alert = Loading()
        dialog = ProgressDialog(activity)
        dialog!!.setProgressStyle(ProgressDialog.STYLE_SPINNER)
        dialog!!.setMessage("Preparing File")
        dialog!!.setCanceledOnTouchOutside(false)
        dialog!!.setCancelable(true)
        binding!!.noChapterTxt.visibility = View.GONE
    }

    override fun onBookSearched(text: String) {
        searchThread = Thread {
            val dataList = ArrayList<ChaptersModel>()
            for (model: ChaptersModel in chaptersList!!) {
                if (model.chapterTitle.toLowerCase().contains(text.toLowerCase())) {
                    dataList.add(model)
                }
            }
            if (activity != null) {
                activity!!.runOnUiThread {
                    if (dataList.size == 0) {
                        binding!!.noChapterTxt.visibility = View.VISIBLE
                    } else {
                        binding!!.noChapterTxt.visibility = View.GONE
                    }
                    chaptersAdapter!!.filterList(dataList)
                }
            }
            searchThread!!.interrupt()
        }
        searchThread!!.start()
    }

    override fun resetSearch() {
        if (searchThread != null) {
            if (searchThread!!.isAlive) {
                searchThread!!.interrupt()
            }
        }
        if (chaptersList!!.size == 0) {
            binding!!.noChapterTxt.visibility = View.VISIBLE
        } else {
            binding!!.noChapterTxt.visibility = View.GONE
        }
        chaptersAdapter!!.filterList(chaptersList)
    }

    override fun onDestroy() {
        super.onDestroy()
        var file1: File
        for (path: String? in filesToDelete!!) {
            file1 = File(path)
            if (file1.exists()) {
                file1.delete()
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PermissionsCode) {
            if (grantResults.size > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(activity, "Permissions Granted Now Try Again.", Toast.LENGTH_SHORT)
                    .show()
            } else {
                Toast.makeText(activity, "Permissions Are Required.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    var downloadId = 0
    override fun onItemClicked(chaptersModel: ChaptersModel) {
        val intent = Intent(activity, PDFActivity::class.java)
        intent.putExtra("chapter", chaptersModel.chapterTitle)
        intent.putExtra("pdf", chaptersModel.pdf)
        startActivity(intent)
    }

    override fun onShareClicked(chaptersModel: ChaptersModel) {}
    override fun onDownloadClicked(chaptersModel: ChaptersModel) {}
    override fun onPdfClicked(chaptersModel: ChaptersModel) {
        Log.d(TAG, "onPdfClicked: " + chaptersModel.pdf)
        val intent = Intent(activity, PDFActivity::class.java)
        intent.putExtra("chapter", chaptersModel.chapterTitle)
        intent.putExtra("pdf", chaptersModel.pdf)
        startActivity(intent)
    }

    override fun menuBtnClicked(chaptersModel: ChaptersModel, view: View) {
        val powerMenu = PowerMenu.Builder(requireActivity())
            .addItem(PowerMenuItem("Remove", false))
            .addItem(PowerMenuItem("Share", false))
            .addItem(PowerMenuItem("Download", false))
            .setAnimation(MenuAnimation.ELASTIC_CENTER) // Animation start point (TOP | RIGHT).
            .setMenuRadius(8f) // sets the corner radius.
            .setMenuShadow(8f) // sets the shadow.
            .setTextColor(ContextCompat.getColor(requireActivity(), R.color.white))
            .setTextGravity(Gravity.CENTER)
            .setTextTypeface(ResourcesCompat.getFont(requireActivity(), R.font.main_font)!!)
            .setTextSize(16)
            .setSelectedTextColor(Color.WHITE)
            .setDividerHeight(2)
            .setMenuColor(Color.WHITE)
            .setMenuColor(ContextCompat.getColor(requireActivity(), R.color.gradientStartColor))
            .setSelectedMenuColor(ContextCompat.getColor(requireActivity(), R.color.white))
            .setAutoDismiss(true)
            .setOnMenuItemClickListener { position, item ->
                Utils.showInterstitialAdWithLoading(requireActivity(),
                    object : Utils.InterstitialAdsCallback {
                        override fun onAdLoaded() {

                        }

                        override fun onAdDismissed(failedToLoad: Boolean) {
                            when (position) {
                                0 -> {
                                    removeBookmarks(chaptersModel)
                                }
                                1 -> {
                                    shareFile(chaptersModel.pdf)
                                }
                                2 -> {
                                    if (Utils.getFolderUri(requireActivity()).trim().isEmpty()) {
                                        Utils.openDocumentTree(
                                            requireActivity(),
                                            Variables.FILE_SAVE_REQUEST_CODE
                                        )
                                    } else {
                                        saveFile(
                                            Uri.parse(Utils.getFolderUri(requireActivity())),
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

    private fun removeBookmarks(chaptersModel: ChaptersModel) {
        alert!!.showDialog(activity)
        val gson = Gson()
        chaptersList!!.remove(chaptersModel)
        val json = gson.toJson(chaptersList)
        SharedPrefsManager.setBookmark(activity, json)
        alert!!.dismiss()
        Toast.makeText(activity, "Bookmark Removed Successfully", Toast.LENGTH_SHORT).show()
        onResume()
    }

    fun shareFile(url: String?) {
        dialog!!.show()
        dialog!!.isIndeterminate = true
        val file: File = File(requireActivity().externalCacheDir, "book.pdf")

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
                Log.d(Variables.TAG, "onStarted: ")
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
                Log.d(Variables.TAG, "onError: " + error.httpResponse + " " + throwable)
                dialog!!.dismiss()
                Toast.makeText(
                    requireActivity(),
                    "Failed To Prepare File To Share.",
                    Toast.LENGTH_SHORT
                ).show()
                fetchListener?.apply {
                    ApplicationClass.fetch?.removeListener(this)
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
                Log.d(Variables.TAG, "onCompleted: " + download.file)
                val fileUri = FileProvider.getUriForFile(
                    requireActivity(),
                    requireActivity().packageName + ".provider",
                    File(download.file)
                )
                val shareIntent = ShareCompat.IntentBuilder.from(requireActivity())
                    .setStream(fileUri) // uri from FileProvider
                    .intent
                    .setAction(Intent.ACTION_SEND) //Change if needed
                    .setData(fileUri)
                    .setType("text/plain")
                    .putExtra(Intent.EXTRA_SUBJECT, getString(R.string.app_name))
                    .putExtra(
                        Intent.EXTRA_TEXT,
                        "Shared Via " + getString(R.string.app_name) + " App, Link : https://play.google.com/store/apps/details?id=" + requireActivity().packageName
                    )
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                startActivity(shareIntent)
                dialog!!.dismiss()
                fetchListener?.apply {
                    ApplicationClass.fetch?.removeListener(this)
                }
            }

            override fun onCancelled(download: Download) {
                dialog!!.cancel()
                dialog!!.dismiss()
                fetchListener?.apply {
                    ApplicationClass.fetch?.removeListener(this)
                }
            }

            override fun onAdded(download: Download) {}
        }
        fetchListener?.apply {
            ApplicationClass.fetch?.addListener(this)
        }
        ApplicationClass.fetch!!.enqueue(request, { updatedRequest ->
            dialog!!.setOnCancelListener { ApplicationClass.fetch!!.cancel(downloadId) }
            dialog!!.isIndeterminate = false
        }) { error ->
            dialog!!.dismiss()
            Toast.makeText(
                requireActivity(),
                "Failed To Prepare File To Share.",
                Toast.LENGTH_SHORT
            ).show()
        }
        downloadId = request.id
    }

    fun saveFile(dirUri: Uri, url: String) {
        val dir = DocumentFile.fromTreeUri(requireActivity(), dirUri)
        if (dir == null || !dir.exists()) {
            Log.d(Variables.TAG, "No Dir")
            Utils.releasePermissions(requireActivity(), dirUri)
            Toast.makeText(
                requireActivity(),
                "This Folder Is Deleted, please choose another!",
                Toast.LENGTH_SHORT
            ).show()
            Utils.openDocumentTree(requireActivity(), Variables.FILE_SAVE_REQUEST_CODE)
        } else {
            val file: DocumentFile? =
                dir.createFile("*/*", System.currentTimeMillis().toString() + ".pdf")

            if (file != null && file.canWrite()) {
                Log.d(Variables.TAG, "file.uri = " + file.uri.toString())
                downloadFile(file.uri, url)
            } else {
                Log.d(Variables.TAG, "no file or cannot write")
                Toast.makeText(requireActivity(), "No file or cannot write!", Toast.LENGTH_SHORT)
                    .show()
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
                Log.d(Variables.TAG, "onError: " + error.httpResponse.toString() + " " + throwable)
                dialog!!.dismiss()
                Toast.makeText(
                    requireActivity(),
                    "Failed To Prepare File To Download.",
                    Toast.LENGTH_SHORT
                ).show()
                fetchListener?.apply {
                    ApplicationClass.fetch?.removeListener(this)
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
                Log.d(Variables.TAG, "onCompleted: " + download.file)
                dialog!!.dismiss()
                Toast.makeText(
                    requireActivity(),
                    "File Saved Successfully.",
                    Toast.LENGTH_SHORT
                ).show()
                fetchListener?.apply {
                    ApplicationClass.fetch?.removeListener(this)
                }
            }

            override fun onCancelled(download: Download) {
                dialog!!.cancel()
                dialog!!.dismiss()
                fetchListener?.apply {
                    ApplicationClass.fetch?.removeListener(this)
                }
            }

            override fun onAdded(download: Download) {}
        }
        fetchListener?.apply {
            ApplicationClass.fetch?.addListener(this)
        }
        ApplicationClass.fetch?.enqueue(request, { updatedRequest ->
            dialog!!.setOnCancelListener { ApplicationClass.fetch?.cancel(downloadId) }
            dialog!!.isIndeterminate = false
        }) { error ->
            dialog!!.dismiss()
            Toast.makeText(
                requireActivity(),
                "Failed To Prepare File To Download.",
                Toast.LENGTH_SHORT
            ).show()
        }
        downloadId = request.id
    }

    companion object {
        fun newInstance(): BookmarksFragment {
            return BookmarksFragment()
        }

        val TAG = "MyTag"
    }
}