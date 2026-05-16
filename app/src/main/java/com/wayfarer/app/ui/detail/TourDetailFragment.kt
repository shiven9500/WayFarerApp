package com.wayfarer.app.ui.detail

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.bumptech.glide.Glide
import com.wayfarer.app.R
import com.wayfarer.app.WayFarerApp
import com.wayfarer.app.databinding.FragmentTourDetailBinding
import com.wayfarer.app.ui.auth.AuthActivity
import com.wayfarer.app.utils.Resource
import android.app.Activity
import androidx.activity.result.contract.ActivityResultContracts
import android.transition.TransitionInflater

class TourDetailFragment : Fragment() {

    private var _binding: FragmentTourDetailBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: DetailViewModel

    private var tourId = ""
    private var tourPrice = 0.0
    private var finalPriceToBook = 0.0

    private val paymentLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.bookTour(tourId, finalPriceToBook)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sharedElementEnterTransition = TransitionInflater.from(requireContext()).inflateTransition(android.R.transition.move)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTourDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.ivTourCover.transitionName = "detail_image"

        viewModel = ViewModelProvider(this)[DetailViewModel::class.java]

        arguments?.let { args ->
            tourId = args.getString("tourId", "")
            // Fixed: Use getFloat to match the NavGraph argument type and avoid crash
            tourPrice = args.getFloat("tourPrice", 0f).toDouble()
            val name = args.getString("tourName", "")
            val summary = args.getString("tourSummary", "")
            val cover = args.getString("tourCover", "")
            val rating = args.getFloat("tourRating", 0f)
            val ratingCount = args.getInt("tourRatingCount", 0)
            val duration = args.getInt("tourDuration", 0)
            // Fixed: Use getStringArray to match what HomeFragment is passing
            val route = args.getStringArray("tourRoute")?.toList() ?: emptyList()

            binding.tvTourName.text = name
            binding.tvTourSummary.text = summary
            binding.tvTourPrice.text = "$${tourPrice.toInt()}"
            binding.tvTourDuration.text = "$duration Days"
            binding.tvTourRating.text = "★ $rating ($ratingCount reviews)"

            setupRouteTimeline(route)

            // All tour images are full URLs from TourDataSource
            Glide.with(requireContext())
                .load(cover)
                .placeholder(R.drawable.bg_tour_placeholder)
                .centerCrop()
                .into(binding.ivTourCover)
        }

        binding.btnBack.setOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }

        binding.btnBook.setOnClickListener {
            val session = (requireActivity().application as WayFarerApp).sessionManager
            if (!session.isLoggedIn()) {
                Toast.makeText(requireContext(), "Please sign in to book", Toast.LENGTH_SHORT).show()
                startActivity(Intent(requireContext(), AuthActivity::class.java))
                return@setOnClickListener
            }
            if (tourId.isNotEmpty()) {
                showBookingBottomSheet()
            }
        }

        viewModel.bookingState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.btnBook.isEnabled = false
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(requireContext(), "🎉 Booking confirmed!", Toast.LENGTH_LONG).show()
                    binding.btnBook.text = "Confirmed ✓"
                    binding.btnBook.isEnabled = false
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    binding.btnBook.isEnabled = true
                    Toast.makeText(requireContext(), state.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun setupRouteTimeline(route: List<String>) {
        binding.layoutRoute.removeAllViews()
        if (route.isEmpty()) {
            val tv = TextView(requireContext()).apply { 
                text = "No route data available"
                setTextColor(Color.GRAY)
            }
            binding.layoutRoute.addView(tv)
            return
        }

        route.forEachIndexed { index, city ->
            val cityView = TextView(requireContext()).apply {
                text = city
                setBackgroundResource(R.drawable.bg_info_chip)
                setPadding(32, 16, 32, 16)
                setTextColor(requireContext().getColor(R.color.text_primary))
                textSize = 13f
            }
            binding.layoutRoute.addView(cityView)

            if (index < route.size - 1) {
                val arrow = TextView(requireContext()).apply {
                    text = " → "
                    textSize = 18f
                    setPadding(16, 0, 16, 0)
                    gravity = Gravity.CENTER
                }
                binding.layoutRoute.addView(arrow)
            }
        }
    }

    private fun showBookingBottomSheet() {
        val bottomSheetDialog = com.google.android.material.bottomsheet.BottomSheetDialog(requireContext())
        val view = layoutInflater.inflate(R.layout.layout_booking_bottom_sheet, null)
        bottomSheetDialog.setContentView(view)

        val tvPrice = view.findViewById<TextView>(R.id.tv_sheet_price)
        val btnConfirm = view.findViewById<View>(R.id.btn_confirm_booking)
        
        val rgHotel = view.findViewById<android.widget.RadioGroup>(R.id.rg_hotel)
        val cbTransfer = view.findViewById<android.widget.CheckBox>(R.id.cb_transfer)
        val cbInsurance = view.findViewById<android.widget.CheckBox>(R.id.cb_insurance)
        val cbTourGuide = view.findViewById<android.widget.CheckBox>(R.id.cb_tour_guide)

        var currentFinalPrice = tourPrice

        fun updatePrice() {
            var extraPrice = 0.0
            when (rgHotel.checkedRadioButtonId) {
                R.id.rb_hotel_4star -> extraPrice += 200.0
                R.id.rb_hotel_5star -> extraPrice += 500.0
            }
            if (cbTransfer.isChecked) extraPrice += 50.0
            if (cbInsurance.isChecked) extraPrice += 100.0
            if (cbTourGuide.isChecked) extraPrice += 150.0
            
            currentFinalPrice = tourPrice + extraPrice
            tvPrice.text = "$${currentFinalPrice.toInt()}"
        }

        // Initial setup
        updatePrice()

        // Listeners
        rgHotel.setOnCheckedChangeListener { _, _ -> updatePrice() }
        cbTransfer.setOnCheckedChangeListener { _, _ -> updatePrice() }
        cbInsurance.setOnCheckedChangeListener { _, _ -> updatePrice() }
        cbTourGuide.setOnCheckedChangeListener { _, _ -> updatePrice() }

        btnConfirm.setOnClickListener {
            finalPriceToBook = currentFinalPrice
            bottomSheetDialog.dismiss()
            
            val intent = Intent(requireContext(), PaymentActivity::class.java)
            intent.putExtra("EXTRA_PRICE", currentFinalPrice)
            paymentLauncher.launch(intent)
        }

        bottomSheetDialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
