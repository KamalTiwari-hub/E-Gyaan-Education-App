package com.project.egyan.fragments

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.androidnetworking.AndroidNetworking
import com.androidnetworking.common.Priority
import com.androidnetworking.error.ANError
import com.androidnetworking.interfaces.JSONObjectRequestListener
import com.project.egyan.R
import com.project.egyan.activity.BooksActivity
import com.project.egyan.activity.ChaptersActivity
import com.project.egyan.activity.MainActivity.BookSearched
import com.project.egyan.adapters.BooksCategoryAdapter
import com.project.egyan.databinding.FragmentHomeBinding
import com.project.egyan.models.BooksCategoryModel
import com.project.egyan.models.BooksModel
import com.project.egyan.utils.Loading
import com.project.egyan.utils.SharedPrefsManager
import com.project.egyan.utils.Variables
import com.project.egyan.utils.Variables.TAG
import org.json.JSONArray
import org.json.JSONObject
import java.util.*

class HomeFragment : Fragment(), BookSearched, BooksCategoryAdapter.OnItemClickListener {

    lateinit var binding: FragmentHomeBinding
    var adapter: BooksCategoryAdapter? = null
    var dataList: ArrayList<BooksCategoryModel>? = null
    var searchThread: Thread? = null
    var alert: Loading? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentHomeBinding.inflate(
            layoutInflater
        )
        dataList = ArrayList()

        alert = Loading()

        adapter = BooksCategoryAdapter(activity, dataList, this)
        binding.booksRecyclerView.layoutManager = LinearLayoutManager(activity)
        binding.booksRecyclerView.adapter = adapter
        binding.nothingFoundTxt.visibility = View.GONE
        binding.loading.visibility = View.VISIBLE

        getCategoriesData()
        return binding.root
    }

    override fun onBookSearched(text: String) {
        searchThread = Thread {
            val filterList = ArrayList<BooksCategoryModel>()
            for (model in dataList!!) {
                if (model.categoryName.lowercase().contains(text.lowercase())) {
                    filterList.add(model)
                }
            }
            requireActivity().runOnUiThread {
                if (filterList.size == 0) {
                    binding.nothingFoundTxt.visibility = View.VISIBLE
                    binding.booksRecyclerView.visibility = View.GONE
                } else {
                    binding.nothingFoundTxt.visibility = View.GONE
                    binding.booksRecyclerView.visibility = View.VISIBLE
                }
                adapter!!.filterList(filterList)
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
        if (dataList!!.size == 0) {
            binding.nothingFoundTxt.visibility = View.VISIBLE
            binding.booksRecyclerView.visibility = View.GONE
        } else {
            binding.nothingFoundTxt.visibility = View.GONE
            binding.booksRecyclerView.visibility = View.VISIBLE
        }
        adapter!!.filterList(dataList)
    }

    private fun getCategoriesData() {
        AndroidNetworking.get(Variables.AIRTABLE_CATEGORIES_TABLE_URL)
            .addHeaders("Authorization", "Bearer " + Variables.API_KEY)
            .setTag("GetCategoriesData")
            .setPriority(Priority.LOW)
            .build()
            .getAsJSONObject(object : JSONObjectRequestListener {
                override fun onResponse(response: JSONObject?) {
                    if (response != null) {
                        val records: JSONArray = response.getJSONArray("records")
                        for (i in 0 until records.length()) {
                            val fields = records.getJSONObject(i).getJSONObject("fields")
                            if (fields.length() > 0) {
                                val model = BooksCategoryModel()
                                try {
                                    model.categoryName = fields.getString("Category")
                                } catch (e: Exception) {
                                    Log.d(TAG, "onResponse: $e")
                                }
                                dataList?.add(model)
                            }
                        }

                        if (dataList?.size!! > 0) {
                            dataList!!.reverse()
                            getBooksData()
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
                    Log.d(TAG, "onError: ${anError?.message}")
                    binding.booksRecyclerView.visibility = View.GONE
                    binding.loading.visibility = View.GONE
                    binding.nothingFoundTxt.visibility = View.VISIBLE
                }

            })

    }

    private fun getBooksData() {
        AndroidNetworking.get(Variables.AIRTABLE_BOOKS_TABLE_URL)
            .addHeaders("Authorization", "Bearer " + Variables.API_KEY)
            .setTag("GetBooksData")
            .setPriority(Priority.LOW)
            .build()
            .getAsJSONObject(object : JSONObjectRequestListener {
                override fun onResponse(response: JSONObject?) {
                    Log.d(TAG, "onResponse: $response")
                    if (response != null) {
                        val records: JSONArray = response.getJSONArray("records")
                        for (position in 0 until dataList!!.size) {
                            for (i in 0 until records.length()) {
                                val fields = records.getJSONObject(i).getJSONObject("fields")
                                if (fields.length() > 0) {
                                    if (fields.getString("Category")
                                            .equals(dataList!![position].categoryName)
                                    ) {
                                        val model = BooksModel()
                                        try {
                                            model.bookCategory = fields.getString("Category")
                                        } catch (e: Exception) {
                                            Log.d(TAG, "onResponse: $e")
                                        }
                                        try {
                                            model.bookType = fields.getString("Type")
                                        } catch (e: Exception) {
                                            Log.d(TAG, "onResponse: $e")
                                        }
                                        try {
                                            model.booksImage = fields.getString("Image")
                                        } catch (e: Exception) {
                                            Log.d(TAG, "onResponse: $e")
                                        }
                                        try {
                                            model.booksTitle = fields.getString("Title")
                                        } catch (e: Exception) {
                                            Log.d(TAG, "onResponse: $e")
                                        }
                                        dataList!![position].addBook(model)
                                    }
                                }
                            }
                            dataList!![position].booksModels.reverse()
                        }

                        if (dataList?.size!! > 0 && dataList!![0].booksModels.size > 0) {
                            binding.booksRecyclerView.visibility = View.VISIBLE
                            binding.loading.visibility = View.GONE
                            binding.nothingFoundTxt.visibility = View.GONE
                            adapter!!.SHOW_SHIMMER = false
                            adapter!!.notifyDataSetChanged()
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
                    Log.d(TAG, "onError: ${anError?.message}")
                    binding.booksRecyclerView.visibility = View.GONE
                    binding.loading.visibility = View.GONE
                    binding.nothingFoundTxt.visibility = View.VISIBLE
                }

            })
    }

    override fun onCategoryClick(booksModel: BooksCategoryModel) {
        val intent = Intent(activity, BooksActivity::class.java)
        intent.putExtra("category", booksModel.categoryName)
        intent.putExtra("booksList", booksModel.booksModels)
        startActivity(intent)
    }

    override fun onBookClick(booksModel: BooksModel) {
        if (Variables.ENABLE_SUBSCRIPTION && booksModel.bookCategory.lowercase().contains("paid")) {
            if (SharedPrefsManager.getIsPremiumUser(activity)) {
                val intent = Intent(activity, ChaptersActivity::class.java)
                intent.putExtra("title", booksModel.booksTitle)
                intent.putExtra("category", booksModel.bookCategory)
                startActivity(intent)
            } else {
                Toast.makeText(
                    activity,
                    getString(R.string.become_a_premium_user_view_this_book),
                    Toast.LENGTH_SHORT
                ).show()
            }
        } else {
            val intent = Intent(activity, ChaptersActivity::class.java)
            intent.putExtra("title", booksModel.booksTitle)
            intent.putExtra("category", booksModel.bookCategory)
            startActivity(intent)
        }
    }

    companion object {
        @JvmStatic
        fun newInstance(): HomeFragment {
            return HomeFragment()
        }
    }
}