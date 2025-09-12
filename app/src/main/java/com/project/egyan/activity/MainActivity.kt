package com.project.egyan.activity

import androidx.appcompat.app.AppCompatActivity
import com.project.egyan.utils.BillingManager.BillingCallbacks
import com.project.egyan.adapters.HomePagerAdapter
import android.os.Bundle
import com.project.egyan.R
import androidx.drawerlayout.widget.DrawerLayout.DrawerListener
import android.widget.Toast
import androidx.core.view.GravityCompat
import android.text.TextWatcher
import android.text.Editable
import android.content.Intent
import android.app.Activity
import android.app.AlertDialog
import android.net.Uri
import android.util.Log
import android.view.MenuItem
import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.core.content.ContextCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.fragment.app.Fragment
import com.project.egyan.databinding.ActivityMainBinding
import com.project.egyan.fragments.BookmarksFragment
import com.project.egyan.fragments.HomeFragment
import com.project.egyan.utils.*
import com.project.egyan.utils.Variables.TAG
import com.google.android.material.navigation.NavigationView

class MainActivity : AppCompatActivity(), NavigationView.OnNavigationItemSelectedListener,
    BillingCallbacks {

    var billingManager: BillingManager? = null
    var binding: ActivityMainBinding? = null
    var homePagerAdapter: HomePagerAdapter? = null
    var bookSearched: BookSearched? = null
    var fragments: ArrayList<Fragment> = ArrayList()

    interface BookSearched {
        fun onBookSearched(text: String)
        fun resetSearch()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding!!.root)

        billingManager = BillingManager(this@MainActivity, this)

        val navigationView = findViewById<NavigationView>(R.id.nav_view)

        if (!Variables.ENABLE_SUBSCRIPTION || SharedPrefsManager.getIsPremiumUser(this@MainActivity)) {
            navigationView.inflateMenu(R.menu.activity_main_drawer)
            binding!!.contentMain.removeAdsContainer.visibility = View.GONE
        } else {
            navigationView.inflateMenu(R.menu.activity_main_drawer_remove_ads)
            binding!!.contentMain.removeAdsContainer.visibility = View.VISIBLE
        }

        navigationView.setNavigationItemSelectedListener(this)

        binding!!.drawerLayout.setDrawerListener(object : DrawerListener {
            override fun onDrawerSlide(drawerView: View, slideOffset: Float) {}
            override fun onDrawerOpened(drawerView: View) {
                window.statusBarColor =
                    ContextCompat.getColor(this@MainActivity, R.color.gradientStartColor)
                window.navigationBarColor =
                    ContextCompat.getColor(this@MainActivity, R.color.gradientStartColor)
            }

            override fun onDrawerClosed(drawerView: View) {
                window.statusBarColor =
                    ContextCompat.getColor(this@MainActivity, R.color.colorPrimaryDark)
                window.navigationBarColor =
                    ContextCompat.getColor(this@MainActivity, R.color.colorPrimaryDark)
            }

            override fun onDrawerStateChanged(newState: Int) {}
        })

        fragments.add(HomeFragment.newInstance())
        fragments.add(BookmarksFragment.newInstance())

        homePagerAdapter = HomePagerAdapter(supportFragmentManager, lifecycle, fragments)

        binding!!.contentMain.viewPager.isUserInputEnabled = false
        binding!!.contentMain.viewPager.adapter = homePagerAdapter
        binding!!.contentMain.searchBar.visibility = View.GONE
        binding!!.contentMain.imgClose.setOnClickListener {
            binding!!.contentMain.removeAdsContainer.visibility = View.GONE
        }
        binding!!.contentMain.removeAdsContainer.setOnClickListener {
            Toast.makeText(applicationContext, "Please Wait...", Toast.LENGTH_SHORT).show()
            billingManager!!.startPurchase()
        }
        binding!!.contentMain.searchIcon.setOnClickListener {
            binding!!.contentMain.searchBar.visibility = View.VISIBLE
        }
        binding!!.contentMain.closeSearchIcon.setOnClickListener {
            hideSoftKeyboard(this@MainActivity)
            binding!!.contentMain.searchBar.visibility = View.GONE
            if (bookSearched != null) {
                bookSearched!!.resetSearch()
            }
            bookSearched = null
            binding!!.contentMain.searchET.setText("")
        }
        binding!!.contentMain.menuIcon.setOnClickListener {
            if (binding!!.drawerLayout.isDrawerOpen(GravityCompat.START)) {
                binding!!.drawerLayout.closeDrawer(GravityCompat.START)
            } else {
                binding!!.drawerLayout.openDrawer(GravityCompat.START)
            }
        }
        binding!!.contentMain.homeLayout.setOnClickListener {
            binding!!.contentMain.viewPager.setCurrentItem(
                0,
                true
            )
        }
        binding!!.contentMain.bookmarkLayout.setOnClickListener {
            binding!!.contentMain.viewPager.setCurrentItem(
                1,
                true
            )
        }
        binding!!.contentMain.searchET.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(charSequence: CharSequence, i: Int, i1: Int, i2: Int) {}
            override fun onTextChanged(charSequence: CharSequence, i: Int, i1: Int, i2: Int) {
                searchBook(charSequence.toString())
            }

            override fun afterTextChanged(editable: Editable) {}
        })
    }

    fun searchBook(text: String) {
        if (text.trim { it <= ' ' }.isEmpty()) {
            if (bookSearched != null) {
                bookSearched!!.resetSearch()
            }
        }

        if (fragments.size > 0) {
            bookSearched = fragments[binding!!.contentMain.viewPager.currentItem] as BookSearched
            bookSearched!!.onBookSearched(text)
        }
    }

    override fun onPurchaseSuccess() {
        Log.d(TAG, "onPurchaseSuccess: ")
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        bookSearched = null
    }

    override fun onBackPressed() {
        if (binding!!.contentMain.searchBar.visibility == View.VISIBLE) {
            binding!!.contentMain.closeSearchIcon.callOnClick()
        } else if (binding!!.drawerLayout.isDrawerOpen(GravityCompat.START)) {
            binding!!.drawerLayout.closeDrawer(GravityCompat.START)
        } else {
            val builder = AlertDialog.Builder(this)
            builder.setMessage("Please Rate Us Before Exiting The App.")
            builder.setCancelable(false)
            builder.setTitle("Exit")
            builder.setPositiveButton("Yes") { dialogInterface, i ->
                finishAffinity()
                finish()
            }
            builder.setNegativeButton("No") { dialogInterface, i -> dialogInterface.cancel() }
            builder.setNeutralButton("Rate App") { dialogInterface, i ->
                val uri = Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
                val sendIntent = Intent(Intent.ACTION_VIEW, uri)
                startActivity(sendIntent)
            }
            val alertDialog = builder.create()
            alertDialog.show()
        }
    }

    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        // Handle navigation view item clicks here.
        val id = item.itemId
        if (id == R.id.nav_home) {
            val homeIntent = Intent(this, MainActivity::class.java)
            homeIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK)
            startActivity(homeIntent)
            finish()
        } else if (id == R.id.nav_share) {
            val sendIntent = Intent()
            sendIntent.action = Intent.ACTION_SEND
            sendIntent.putExtra(
                Intent.EXTRA_TEXT,
                "Download " + getString(R.string.app_name) + " At: https://play.google.com/store/apps/details?id=" + packageName
            )
            sendIntent.type = "text/plain"
            startActivity(sendIntent)
        } else if (id == R.id.nav_privacy) {
            val uri = Uri.parse(Variables.PRIVACY_POLICY_URL)
            val sendIntent = Intent(Intent.ACTION_VIEW, uri)
            startActivity(sendIntent)
        } else if (id == R.id.nav_rateUs) {
            val uri = Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
            val sendIntent = Intent(Intent.ACTION_VIEW, uri)
            startActivity(sendIntent)
        } else if (id == R.id.nav_moreApps) {
            val uri = Uri.parse(Variables.MORE_APPS_URL)
            val sendIntent = Intent(Intent.ACTION_VIEW, uri)
            startActivity(sendIntent)
        } else if (id == R.id.nav_contact) {
            val contactDialog = ContactDialog()
            contactDialog.show(supportFragmentManager, "ContactDialog")
        } else if (id == R.id.nav_exit) {
            finish()
        } else if (id == R.id.nav_removeAds) {
            Toast.makeText(applicationContext, "Please Wait...", Toast.LENGTH_SHORT).show()
            billingManager!!.startPurchase()
        }
        val drawer = findViewById<DrawerLayout>(R.id.drawer_layout)
        drawer.closeDrawer(GravityCompat.START)
        return true
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode == RESULT_OK && requestCode == Variables.FILE_SAVE_REQUEST_CODE) {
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
                        Utils.openDocumentTree(
                            this,
                            Variables.FILE_SAVE_REQUEST_CODE
                        )
                        return
                    }
                    val takeFlags =
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    contentResolver.takePersistableUriPermission(treeUri, takeFlags)
                    Utils.setFolderUri(this, treeUri.toString())
                }
            }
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

        fun hideSoftKeyboard(view: View?) {
            if (view != null) {
                val inputManager =
                    view.context.getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                inputManager?.hideSoftInputFromWindow(view.windowToken, 0)
            }
        }
    }
}