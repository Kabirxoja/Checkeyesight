package uz.kabir.checkeyesight.language

import android.content.Context.MODE_PRIVATE
import android.os.Bundle
import android.view.*
import androidx.fragment.app.Fragment
import androidx.navigation.findNavController
import uz.kabir.checkeyesight.R
import uz.kabir.checkeyesight.databinding.FragmentChooseLanguageBinding
import uz.kabir.checkeyesight.language.Constants.KEY_PENDING_NAV

class ChooseLanguageFragment : Fragment() {

    private var _binding: FragmentChooseLanguageBinding? = null
    private val binding get() = _binding!!
    private var selectedLanguageCountry = ""
    private var selectedLanguageCode = ""
    private val navController by lazy(LazyThreadSafetyMode.NONE) {
        view?.findNavController()
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View? {
        _binding = FragmentChooseLanguageBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val currentLanguage = LanguageHelper.currentLanguageTag()?.substringBefore('-').orEmpty()

        val languages = listOf(
            Language("uz", "UZ", binding.btnUzbekSelected, binding.txtUzbek),
            Language("en", "US", binding.btnEnglishSelected, binding.txtUk),
            Language("ru", "RU", binding.btnRussianSelected, binding.txtRussia),
            Language("kaa", "", binding.btnKarakalpakSelected, binding.txtKarakalpak),
            Language("fr", "FR", binding.btnFrenchSelected, binding.txtFrance),
            Language("es", "ES", binding.btnSpanishSelected, binding.txtSpain),
            Language("pt", "PT", binding.btnPortugueseSelected, binding.txtPortugal),
        )


        languages.forEach { language ->
            language.button.setOnClickListener {
                selectedLanguageCode = language.code
                selectedLanguageCountry = language.country
                binding.complete.visibility = View.VISIBLE
                updateUI(language, languages)
            }
        }


        languages.find {
            it.code == currentLanguage
        }?.let {
            updateUI(it, languages)
        }


        binding.complete.setOnClickListener {

            if (selectedLanguageCode.isBlank()) return@setOnClickListener

            val pref = requireContext().getSharedPreferences(
                Constants.SHARED_PREFERENCE_NAME,
                MODE_PRIVATE
            )

            pref.edit()
                .putBoolean(KEY_PENDING_NAV, true)
                .apply()

            binding.complete.isEnabled = false
            binding.root.animate()
                .alpha(0f)
                .setDuration(120L)
                .withEndAction {
                    // AppCompat recreates the activity to apply its locale.
                    // Fading the current surface out first prevents the
                    // default blank/black frame from being visible.
                    requireActivity().overridePendingTransition(
                        android.R.anim.fade_in,
                        android.R.anim.fade_out,
                    )
                    LanguageHelper.setApplicationLocale(
                        selectedLanguageCode,
                        selectedLanguageCountry,
                    )
                }
                .start()
        }


    }

    fun updateUI(selectedLanguage: Language, allLanguage: List<Language>) {
        allLanguage.forEach { language ->
            if (language.code == selectedLanguage.code) {
                language.button.setBackgroundResource(R.drawable.bg_language_select)
                language.textView.setTextColor(resources.getColor(R.color.dark_and_light))
            } else {
                language.button.setBackgroundResource(R.drawable.bg_language_unselect)
                language.textView.setTextColor(resources.getColor(R.color.white))
            }
        }
    }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setHasOptionsMenu(true)
    }

    override fun onPrepareOptionsMenu(menu: Menu) {
        super.onPrepareOptionsMenu(menu)
        menu.removeItem(R.id.info_uz)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null

    }

}
