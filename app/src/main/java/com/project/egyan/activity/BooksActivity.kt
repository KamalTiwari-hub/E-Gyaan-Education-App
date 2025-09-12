package com.project.egyan.activity

import androidx.appcompat.app.AppCompatActivity
import com.project.egyan.adapters.BooksAdapter
import com.project.egyan.models.BooksModel
import com.project.egyan.utils.Loading
import android.os.Bundle
import android.widget.Toast
import androidx.recyclerview.widget.GridLayoutManager
import android.text.TextWatcher
import android.text.Editable
import com.project.egyan.utils.SharedPrefsManager
import android.content.Intent
import com.project.egyan.R
import android.app.Activity
import android.view.View
import android.view.inputmethod.InputMethodManager
import com.project.egyan.databinding.ActivityBooksBinding
import com.project.egyan.utils.Utils
import java.lang.Exception
import java.util.ArrayList

class BooksActivity : AppCompatActivity(), BooksAdapter.OnItemClickListener {

    lateinit var binding: ActivityBooksBinding
    var adapter: BooksAdapter? = null
    var booksList: ArrayList<BooksModel>? = null
    var searchThread: Thread? = null
    var category: String? = null
    var clickedTimes = 0
    var alert: Loading? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityBooksBinding.inflate(layoutInflater)
        setContentView(binding.root)

        try {
            category = intent.getStringExtra("category")
            binding.titleText.text = category
            booksList = intent.getSerializableExtra("booksList") as ArrayList<BooksModel>?
        } catch (e: Exception) {
            Toast.makeText(this, "Some Error Occurred, Please Try Again.", Toast.LENGTH_SHORT)
                .show()
            binding.noBooksTxt.visibility = View.VISIBLE
            booksList = ArrayList()
        }

        alert = Loading()
        adapter = BooksAdapter(this@BooksActivity, booksList, this)
        binding.booksRecyclerView.layoutManager = GridLayoutManager(this@BooksActivity, 2)
        binding.booksRecyclerView.adapter = adapter
        adapter!!.SHOW_SHIMMER = false
        adapter!!.notifyDataSetChanged()
        binding.noBooksTxt.visibility = View.GONE
        Utils.loadBannerAd(this, binding.bannerContainer)
        binding.searchIcon.setOnClickListener { binding.searchBar.visibility = View.VISIBLE }
        binding.backBtn.setOnClickListener { onBackPressed() }
        binding.closeSearchIcon.setOnClickListener {
            hideSoftKeyboard(this@BooksActivity)
            binding.searchBar.visibility = View.GONE
            resetSearch()
            binding.searchET.setText("")
        }
        binding.searchET.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(charSequence: CharSequence, i: Int, i1: Int, i2: Int) {}
            override fun onTextChanged(charSequence: CharSequence, i: Int, i1: Int, i2: Int) {
                searchBook(charSequence.toString())
            }

            override fun afterTextChanged(editable: Editable) {}
        })
    }

    fun resetSearch() {
        if (searchThread != null) {
            if (searchThread!!.isAlive) {
                searchThread!!.interrupt()
            }
        }
        if (booksList!!.size == 0) {
            binding.noBooksTxt.visibility = View.VISIBLE
        } else {
            binding.noBooksTxt.visibility = View.GONE
        }
        adapter!!.filterList(booksList)
    }

    fun searchBook(text: String) {
        if (text.trim { it <= ' ' }.isEmpty()) {
            resetSearch()
            return
        }
        searchThread = Thread {
            val dataList = ArrayList<BooksModel>()
            for (model in booksList!!) {
                if (model.booksTitle.toLowerCase().contains(text.toLowerCase())) {
                    dataList.add(model)
                }
            }
            runOnUiThread {
                if (dataList.size == 0) {
                    binding.noBooksTxt.visibility = View.VISIBLE
                } else {
                    binding.noBooksTxt.visibility = View.GONE
                }
                adapter!!.filterList(dataList)
            }
            searchThread!!.interrupt()
        }
        searchThread!!.start()
    }

    override fun onBackPressed() {
        if (binding.searchBar.visibility == View.VISIBLE) {
            binding.closeSearchIcon.callOnClick()
        } else {
            super.onBackPressed()
            finish()
        }
    }

    override fun onItemClick(booksModel: BooksModel) {
        clickedTimes += 1
        if (booksModel.bookCategory.toLowerCase().contains("paid")) {
            if (SharedPrefsManager.getIsPremiumUser(this@BooksActivity)) {
                val intent = Intent(this@BooksActivity, ChaptersActivity::class.java)
                intent.putExtra("title", booksModel.booksTitle)
                intent.putExtra("category", booksModel.bookCategory)
                startActivity(intent)
            } else {
                Toast.makeText(
                    this@BooksActivity,
                    getString(R.string.become_a_premium_user_view_this_book),
                    Toast.LENGTH_SHORT
                ).show()
            }
        } else {
            val intent = Intent(this@BooksActivity, ChaptersActivity::class.java)
            intent.putExtra("title", booksModel.booksTitle)
            intent.putExtra("category", booksModel.bookCategory)
            startActivity(intent)
        }
    }

    companion object {
        fun hideSoftKeyboard(activity: Activity?) {
            if (activity != null) {
                val inputManager =
                    activity.getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                if (activity.currentFocus != null && inputManager != null) {
                    inputManager.hideSoftInputFromWindow(activity.currentFocus!!.windowToken, 0)
                    inputManager.hideSoftInputFromInputMethod(
                        activity.currentFocus!!.windowToken,
                        0
                    )
                }
            }
        }
    }
}