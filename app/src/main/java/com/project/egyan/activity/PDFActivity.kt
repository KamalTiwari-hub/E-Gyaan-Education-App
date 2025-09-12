package com.project.egyan.activity

import android.app.ProgressDialog
import android.os.AsyncTask
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.speech.tts.TextToSpeech
import android.speech.tts.TextToSpeech.OnInitListener
import android.speech.tts.Voice
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.project.egyan.ApplicationClass.Companion.fetch
import com.project.egyan.databinding.ActivityPdfBinding
import com.project.egyan.utils.Loading
import com.project.egyan.utils.SharedPrefsManager
import com.project.egyan.utils.Variables
import com.project.egyan.utils.Variables.TAG
import com.itextpdf.text.pdf.PdfReader
import com.itextpdf.text.pdf.parser.PdfTextExtractor
import com.tonyodev.fetch2.*
import com.tonyodev.fetch2core.DownloadBlock
import java.io.BufferedInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.*

class PDFActivity : AppCompatActivity(), OnInitListener {

    lateinit var binding: ActivityPdfBinding
    var dialog: ProgressDialog? = null
    var alert: Loading? = null
    var pdfLink: String? = null
    var chapter: String? = null
    var pdfPath: String? = null
    var text: StringBuilder? = null
    var textToSpeech: TextToSpeech? = null
    var fetchListener: FetchListener? = null
    var downloadId = 0
    var handlerThread: HandlerThread? = null
    var ttsHandler: Handler? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityPdfBinding.inflate(layoutInflater)
        setContentView(binding.root)

        try {
            pdfLink = null
            chapter = intent.getStringExtra("chapter")
            pdfLink = intent.getStringExtra("pdf")
        } catch (e: Exception) {
            Toast.makeText(this, "Some Error Occured, Please Try Again.", Toast.LENGTH_SHORT).show()
        }
        dialog = ProgressDialog(this@PDFActivity)
        dialog!!.setTitle("Loading...")
        dialog!!.setMessage("Opening Please Wait...")
        dialog!!.setCanceledOnTouchOutside(false)
        alert = Loading()

        binding.textToSpeechBtn.setOnClickListener {
            if (SharedPrefsManager.getSpeakEnabled(this@PDFActivity)) {
                if (handlerThread == null || ttsHandler == null) {
                    handlerThread = HandlerThread("HandlerThread")
                    handlerThread!!.start()
                    ttsHandler = Handler(handlerThread!!.looper)
                }
                if (textToSpeech != null) {
                    if (textToSpeech!!.isSpeaking) {
                        ttsHandler!!.post {
                            Log.d(TAG, "Thread: " + Thread.currentThread().name)
                            textToSpeech!!.stop()
                        }
                    } else {
                        if (text != null && pdfPath != null) {
                            Log.d(Variables.TAG, "onClick: Speaking")
                            speech(text.toString())
                        } else {
                            downloadTextToSpeechFile(pdfLink!!)
                        }
                    }
                } else {
                    downloadTextToSpeechFile(pdfLink!!)
                }
            } else {
                Toast.makeText(
                    this@PDFActivity,
                    "Become a PREMIUM USER to avail this feature.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        dialog!!.show()
        RetrievePdfStream().execute(pdfLink)
    }

    override fun onBackPressed() {
        super.onBackPressed()
        finish()
    }

    override fun onInit(result: Int) {
        if (result == TextToSpeech.SUCCESS) {
//            if (result == TextToSpeech.LANG_MISSING_DATA ||
//                    result == TextToSpeech.LANG_NOT_SUPPORTED) {
//                // Lanuage data is missing or the language is not supported.
//                Log.d(TAG, "Language is not available.");
//            }
            val a: MutableSet<String> = HashSet()
            a.add("male") //here you can give male if you want to select male voice.
            //Voice v=new Voice("en-us-x-sfg#female_2-local",new Locale("en","US"),400,200,true,a);
            val v = Voice("en-us-x-sfg#male_2-local", Locale("en", "US"), 400, 200, true, a)
            textToSpeech!!.voice = v
            textToSpeech!!.setSpeechRate(0.9f)
            textToSpeech!!.setPitch(0.9f)
            textToSpeech!!.language = Locale.US

//             int result = T2S.setLanguage(Locale.US);
            val res = textToSpeech!!.setVoice(v)
            Log.d(TAG, "onInit: $res")
            speech(text.toString())
        } else {
            Log.d(TAG, "Initialization Failed!")
        }
    }

    inner class RetrievePdfStream : AsyncTask<String?, Void?, InputStream?>() {

        override fun doInBackground(vararg strings: String?): InputStream? {
            var inputStream: InputStream? = null
            try {
                val url = URL(strings[0])
                val urlConnection = url.openConnection() as HttpURLConnection
                if (urlConnection.responseCode == 200) {
                    inputStream = BufferedInputStream(urlConnection.inputStream)
                    Log.d(Variables.TAG, "\n\n Success\n")
                }
            } catch (e: IOException) {
                dialog!!.dismiss()
                Log.d(
                    Variables.TAG, "doInBackground: ${e.message}".trimIndent()
                )
                finish()
                return null
            }
            return inputStream
        }

        override fun onPostExecute(inputStream: InputStream?) {
            Log.d(Variables.TAG, "\n\nSuccess Again\n $inputStream")
            binding.pdfViewer.fromStream(inputStream)
                .enableSwipe(true)
                .defaultPage(0)
                .enableDoubletap(true).onPageChange { page, pageCount ->
                    binding.pdfPageTxt.text = (page + 1).toString() + " / " + pageCount
                }
                .load()
            binding.pdfViewer.fitToWidth()
            dialog!!.dismiss()
        }
    }

    private fun downloadTextToSpeechFile(url: String?) {
        dialog!!.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL)
        dialog!!.setMessage("Preparing Please Wait...")
        dialog!!.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL)
        dialog!!.max = 100
        dialog!!.progress = 0
        dialog!!.isIndeterminate = true
        dialog!!.show()
        val file = File(externalCacheDir, "book.pdf")
        if (file.exists()) {
            file.delete()
        }
        val request = Request(url!!, file.path)
        request.priority = Priority.HIGH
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
                    this@PDFActivity,
                    "Failed To Prepare File To Download.",
                    Toast.LENGTH_SHORT
                ).show()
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
                pdfPath = download.file
                Thread {
                    try {
                        text = java.lang.StringBuilder()
                        val reader = PdfReader(pdfPath)
                        val n = reader.numberOfPages
                        for (i in 0 until n) {
                            text!!.append(PdfTextExtractor.getTextFromPage(reader, i + 1))
                                .append("\n") //Extracting the content from the different pages
                        }
                        Log.d(TAG, "Final Text $text")
                        reader.close()
                        runOnUiThread { dialog!!.dismiss() }
                        ttsHandler?.post(Runnable {
                            Log.d(
                                TAG,
                                "Thread: " + Thread.currentThread().name
                            )
                            textToSpeech = TextToSpeech(applicationContext, this@PDFActivity)
                        })
                    } catch (e: java.lang.Exception) {
                        runOnUiThread { dialog!!.dismiss() }
                        Log.d(TAG, "onCreate: Error : " + e.message)
                    }
                }.start()
            }

            override fun onCancelled(download: Download) {
                dialog!!.cancel()
                dialog!!.dismiss()
            }

            override fun onAdded(download: Download) {}
        }
        fetch?.addListener(fetchListener!!)
        fetch?.enqueue(request, { updatedRequest ->
            dialog!!.setOnCancelListener { fetch?.cancel(downloadId) }
            dialog!!.isIndeterminate = false
        }) { error ->
            dialog!!.dismiss()
            Toast.makeText(
                this@PDFActivity,
                "Failed To Prepare File To Download.",
                Toast.LENGTH_SHORT
            )
                .show()
        }
        downloadId = request.id
    }

    private fun speech(charSequence: String) {
        ttsHandler?.post(Runnable {
            Log.d(TAG, "Thread: " + Thread.currentThread().name)
            val position = 0
            val sizeOfChar = charSequence.length
            val testStri = charSequence.substring(position, sizeOfChar)
            var next = 20
            var pos = 0
            while (true) {
                var temp = ""
                try {
                    temp = testStri.substring(pos, next)
                    val params = HashMap<String, String>()
                    params[TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID] = temp
                    textToSpeech!!.speak(temp, TextToSpeech.QUEUE_ADD, params)
                    pos += 20
                    next += 20
                } catch (e: java.lang.Exception) {
                    temp = testStri.substring(pos)
                    textToSpeech!!.speak(temp, TextToSpeech.QUEUE_ADD, null, null)
                    break
                }
            }
        })
    }

    public override fun onPause() {
        if (textToSpeech != null) {
            if (textToSpeech!!.isSpeaking) {
                if (ttsHandler != null) {
                    ttsHandler!!.post {
                        Log.d(TAG, "Thread: " + Thread.currentThread().name)
                        textToSpeech!!.stop()
                    }
                }
            }
        }
        super.onPause()
    }

    override fun onDestroy() {
        if (textToSpeech != null) {
            ttsHandler!!.post {
                textToSpeech!!.stop()
                textToSpeech!!.shutdown()
            }
        }
        if (ttsHandler != null) {
            ttsHandler = null
        }
        if (handlerThread != null) {
            handlerThread!!.interrupt()
            handlerThread = null
        }
        super.onDestroy()
    }

}