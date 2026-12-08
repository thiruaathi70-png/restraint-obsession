/**
 * Restraint Obsession — Shared Indian Location Registry & Rehabilitation UI Helpers
 * Focuses on complete 38 Tamil Nadu districts while remaining extensible across India.
 */
(function (global) {
    'use strict';

    var TAMIL_NADU_DISTRICTS = [
        'Ariyalur', 'Chengalpattu', 'Chennai', 'Coimbatore', 'Cuddalore',
        'Dharmapuri', 'Dindigul', 'Erode', 'Kallakurichi', 'Kancheepuram',
        'Kanniyakumari', 'Karur', 'Krishnagiri', 'Madurai', 'Mayiladuthurai',
        'Nagapattinam', 'Namakkal', 'Perambalur', 'Pudukkottai', 'Ramanathapuram',
        'Ranipet', 'Salem', 'Sivaganga', 'Tenkasi', 'Thanjavur',
        'The Nilgiris', 'Theni', 'Thoothukudi', 'Tiruchirappalli', 'Tirunelveli',
        'Tirupathur', 'Tiruppur', 'Tiruvallur', 'Tiruvannamalai', 'Tiruvarur',
        'Vellore', 'Viluppuram', 'Virudhunagar'
    ];

    var STATE_DISTRICTS = {
        'Tamil Nadu': TAMIL_NADU_DISTRICTS,
        'Puducherry': ['Puducherry', 'Karaikal', 'Mahe', 'Yanam'],
        'Kerala': [
            'Alappuzha', 'Ernakulam', 'Idukki', 'Kannur', 'Kasaragod', 'Kollam',
            'Kottayam', 'Kozhikode', 'Malappuram', 'Palakkad', 'Pathanamthitta',
            'Thiruvananthapuram', 'Thrissur', 'Wayanad'
        ],
        'Karnataka': [
            'Bagalkot', 'Ballari', 'Belagavi', 'Bengaluru Rural', 'Bengaluru Urban',
            'Bidar', 'Chamarajanagar', 'Chikkamagaluru', 'Chitradurga', 'Dakshina Kannada',
            'Davanagere', 'Dharwad', 'Hassan', 'Kalaburagi', 'Kodagu', 'Kolar',
            'Mandya', 'Mysuru', 'Raichur', 'Shivamogga', 'Tumakuru', 'Udupi', 'Vijayapura'
        ],
        'Andhra Pradesh': [
            'Anantapur', 'Chittoor', 'East Godavari', 'Guntur', 'Kadapa', 'Krishna',
            'Kurnool', 'Nellore', 'Prakasam', 'Srikakulam', 'Tirupati', 'Visakhapatnam',
            'Vizianagaram', 'West Godavari'
        ],
        'Telangana': [
            'Adilabad', 'Hyderabad', 'Karimnagar', 'Khammam', 'Mahabubnagar',
            'Medak', 'Nalgonda', 'Nizamabad', 'Rangareddy', 'Sangareddy', 'Warangal'
        ],
        'Maharashtra': [
            'Ahmednagar', 'Aurangabad', 'Kolhapur', 'Mumbai City', 'Mumbai Suburban',
            'Nagpur', 'Nashik', 'Pune', 'Raigad', 'Satara', 'Solapur', 'Thane'
        ],
        'Delhi': [
            'Central Delhi', 'East Delhi', 'New Delhi', 'North Delhi', 'North West Delhi',
            'South Delhi', 'South West Delhi', 'West Delhi'
        ],
        'Gujarat': [
            'Ahmedabad', 'Amreli', 'Anand', 'Bharuch', 'Bhavnagar', 'Gandhinagar',
            'Jamnagar', 'Junagadh', 'Kutch', 'Rajkot', 'Surat', 'Vadodara'
        ],
        'Rajasthan': [
            'Ajmer', 'Alwar', 'Bikaner', 'Jaipur', 'Jaisalmer', 'Jodhpur',
            'Kota', 'Sikar', 'Udaipur'
        ],
        'West Bengal': [
            'Bankura', 'Bardhaman', 'Darjeeling', 'Hooghly', 'Howrah', 'Jalpaiguri',
            'Kolkata', 'Murshidabad', 'Nadia', 'North 24 Parganas', 'Siliguri', 'South 24 Parganas'
        ],
        'Uttar Pradesh': [
            'Agra', 'Aligarh', 'Ayodhya', 'Bareilly', 'Ghaziabad', 'Gorakhpur',
            'Jhansi', 'Kanpur Nagar', 'Lucknow', 'Mathura', 'Meerut', 'Noida (Gautam Buddha Nagar)',
            'Prayagraj', 'Varanasi'
        ],
        'Madhya Pradesh': [
            'Bhopal', 'Gwalior', 'Indore', 'Jabalpur', 'Rewa', 'Sagar', 'Satna', 'Ujjain'
        ],
        'Punjab': [
            'Amritsar', 'Bathinda', 'Jalandhar', 'Ludhiana', 'Mohali', 'Patiala'
        ],
        'Haryana': [
            'Ambala', 'Faridabad', 'Gurugram', 'Hisar', 'Karnal', 'Panipat', 'Rohtak', 'Sonipat'
        ],
        'Bihar': ['Bhagalpur', 'Darbhanga', 'Gaya', 'Muzaffarpur', 'Patna', 'Purnia'],
        'Odisha': ['Balasore', 'Berhampur', 'Bhubaneswar (Khordha)', 'Cuttack', 'Puri', 'Rourkela', 'Sambalpur'],
        'Assam': ['Dibrugarh', 'Guwahati (Kamrup Metro)', 'Jorhat', 'Silchar', 'Tezpur'],
        'Goa': ['North Goa', 'South Goa'],
        'Jharkhand': ['Bokaro', 'Dhanbad', 'Hazaribagh', 'Jamshedpur', 'Ranchi'],
        'Chhattisgarh': ['Bilaspur', 'Durg', 'Korba', 'Raigarh', 'Raipur'],
        'Uttarakhand': ['Dehradun', 'Haridwar', 'Haldwani (Nainital)', 'Rishikesh', 'Roorkee'],
        'Himachal Pradesh': ['Dharamshala (Kangra)', 'Kullu', 'Mandi', 'Shimla', 'Solan'],
        'Jammu and Kashmir': ['Anantnag', 'Baramulla', 'Jammu', 'Srinagar', 'Udhampur'],
        'Chandigarh': ['Chandigarh']
    };

    var ALL_STATES = Object.keys(STATE_DISTRICTS);

    function escapeHtml(val) {
        if (val === null || val === undefined) return '';
        return String(val)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    }

    function getDepthPrefix() {
        var path = (global.location && global.location.pathname) ? global.location.pathname : '';
        if (/\/(member|counselor|admin|visitor)\//.test(path)) {
            return '../';
        }
        return '';
    }

    function resolveAssetUrl(url) {
        var clean = url ? String(url).trim() : '';
        if (!clean) {
            clean = 'assets/resources-wellness.png';
        }
        if (/^(https?:)?\/\//i.test(clean) || clean.indexOf('data:') === 0) {
            return clean;
        }
        if (clean.indexOf('/') === 0) {
            return clean;
        }
        if (clean.indexOf('../') === 0) {
            return clean;
        }
        return getDepthPrefix() + clean;
    }

    function resolvePageUrl(relativeFromRoot) {
        if (!relativeFromRoot) return '#';
        return getDepthPrefix() + relativeFromRoot.replace(/^\/+/, '');
    }

    function populateStateSelect(selectEl, selectedState, placeholderText) {
        if (!selectEl) return;
        var placeholder = placeholderText || 'Select State';
        selectEl.innerHTML = '';
        var defaultOpt = document.createElement('option');
        defaultOpt.value = '';
        defaultOpt.textContent = placeholder;
        defaultOpt.disabled = true;
        if (!selectedState || !String(selectedState).trim()) {
            defaultOpt.selected = true;
        }
        selectEl.appendChild(defaultOpt);

        ALL_STATES.forEach(function (st) {
            var opt = document.createElement('option');
            opt.value = st;
            opt.textContent = st;
            if (selectedState && selectedState.toLowerCase() === st.toLowerCase()) {
                opt.selected = true;
            }
            selectEl.appendChild(opt);
        });

        // Preserve any legacy/unlisted state value cleanly
        if (selectedState && ALL_STATES.every(function (s) { return s.toLowerCase() !== selectedState.toLowerCase(); })) {
            var customOpt = document.createElement('option');
            customOpt.value = selectedState;
            customOpt.textContent = selectedState;
            customOpt.selected = true;
            selectEl.appendChild(customOpt);
        }
    }

    function getDistrictsForState(stateName) {
        if (!stateName) return [];
        var keys = Object.keys(STATE_DISTRICTS);
        for (var i = 0; i < keys.length; i++) {
            if (keys[i].toLowerCase() === String(stateName).trim().toLowerCase()) {
                return STATE_DISTRICTS[keys[i]].slice();
            }
        }
        return [];
    }

    function populateDistrictSelect(stateName, districtEl, selectedDistrict, placeholderText) {
        if (!districtEl) return;
        var placeholder = placeholderText || (stateName ? 'Select District' : 'Select State First');
        districtEl.innerHTML = '';
        var defaultOpt = document.createElement('option');
        defaultOpt.value = '';
        defaultOpt.textContent = placeholder;
        defaultOpt.disabled = true;
        if (!selectedDistrict || !String(selectedDistrict).trim()) {
            defaultOpt.selected = true;
        }
        districtEl.appendChild(defaultOpt);

        var districts = getDistrictsForState(stateName);
        var matched = false;
        districts.forEach(function (d) {
            var opt = document.createElement('option');
            opt.value = d;
            opt.textContent = d;
            if (selectedDistrict && selectedDistrict.trim().toLowerCase() === d.toLowerCase()) {
                opt.selected = true;
                matched = true;
            }
            districtEl.appendChild(opt);
        });

        if (selectedDistrict && selectedDistrict.trim() && !matched) {
            var legacyOpt = document.createElement('option');
            legacyOpt.value = selectedDistrict.trim();
            legacyOpt.textContent = selectedDistrict.trim();
            legacyOpt.selected = true;
            districtEl.appendChild(legacyOpt);
        }
    }

    function initStateDistrictDropdowns(stateEl, districtEl, initialState, initialDistrict) {
        if (!stateEl || !districtEl) return;
        var chosenState = initialState ? String(initialState).trim() : '';
        populateStateSelect(stateEl, chosenState, 'Select State');
        if (chosenState) {
            stateEl.value = chosenState;
            populateDistrictSelect(chosenState, districtEl, initialDistrict || '', 'Select District');
        } else {
            populateDistrictSelect('', districtEl, '', 'Select State First');
        }

        stateEl.addEventListener('change', function () {
            populateDistrictSelect(this.value, districtEl, '', this.value ? 'Select District' : 'Select State First');
        });
    }

    function getMatchBadgeHtml(center) {
        if (!center || !center.matchTier) return '';
        if (center.matchTier === 'SAME_DISTRICT') {
            return '<span class="badge bg-success-subtle text-success border border-success-subtle rounded-pill">'
                 + '<i class="bi bi-geo-alt-fill me-1"></i>Same District</span>';
        }
        if (center.matchTier === 'NEARBY_DISTRICT') {
            return '<span class="badge bg-info-subtle text-info-emphasis border border-info-subtle rounded-pill">'
                 + '<i class="bi bi-compass me-1"></i>Nearby District</span>';
        }
        return '<span class="badge bg-secondary-subtle text-secondary border rounded-pill">'
             + '<i class="bi bi-map me-1"></i>Other Locations</span>';
    }

    function renderCenterCard(center, options) {
        var opts = options || {};
        var colClass = opts.colClass || 'col-md-6 col-lg-4';
        var showRecommendationMeta = !!opts.showRecommendationMeta;
        var imgSrc = resolveAssetUrl(center.imageUrl);
        var fallbackImg = resolveAssetUrl('assets/resources-wellness.png');
        var detailHref = resolvePageUrl('rehab-detail.html?id=' + encodeURIComponent(center.centerId));

        var locationParts = [];
        if (center.area) locationParts.push(center.area);
        if (center.city) locationParts.push(center.city);
        if (center.state) locationParts.push(center.state);
        var locationText = locationParts.join(', ');
        var districtText = center.district ? (center.district + ' District') : (center.city || 'Not specified');

        var desc = center.description || '';
        var shortDesc = desc.length > 130 ? desc.substring(0, 127) + '...' : desc;

        var phoneDisplay = (center.hasValidPhone && center.contactNumber)
            ? '<span class="fw-semibold text-dark">' + escapeHtml(center.contactNumber) + '</span>'
            : '<span class="text-muted fst-italic">Contact number unavailable</span>';

        var matchBadge = showRecommendationMeta ? getMatchBadgeHtml(center) : '';
        var distanceBadge = (showRecommendationMeta && center.distanceKm !== null && center.distanceKm !== undefined)
            ? '<span class="badge bg-primary-subtle text-primary border border-primary-subtle rounded-pill">'
              + '<i class="bi bi-signpost-2 me-1"></i>' + escapeHtml(Number(center.distanceKm).toFixed(1)) + ' km away</span>'
            : '';

        var categoryBadge = center.category
            ? '<span class="badge bg-dark bg-opacity-75 text-white position-absolute top-0 start-0 m-3 rounded-pill">'
              + escapeHtml(center.category) + '</span>'
            : '';

        return ''
            + '<div class="' + escapeHtml(colClass) + '">'
            + '  <div class="card border-0 shadow-sm rounded-4 h-100 overflow-hidden rehab-card-dynamic">'
            + '    <div class="position-relative" style="height: 190px; background: #eef3f1;">'
            + '      <img src="' + escapeHtml(imgSrc) + '" alt="' + escapeHtml(center.centerName) + '"'
            + '           class="w-100 h-100" style="object-fit: cover;"'
            + '           onerror="this.onerror=null;this.src=\'' + escapeHtml(fallbackImg) + '\';">'
            +        categoryBadge
            + '    </div>'
            + '    <div class="card-body d-flex flex-column p-4">'
            + (matchBadge || distanceBadge
                ? '      <div class="d-flex flex-wrap gap-2 mb-2">' + matchBadge + distanceBadge + '</div>'
                : '')
            + '      <h5 class="fw-bold text-dark mb-2">' + escapeHtml(center.centerName) + '</h5>'
            + '      <div class="small text-muted mb-1"><i class="bi bi-geo-alt-fill text-primary me-1"></i><strong>District:</strong> ' + escapeHtml(districtText) + '</div>'
            + '      <div class="small text-muted mb-1"><i class="bi bi-pin-map me-1 text-secondary"></i><strong>Location:</strong> ' + escapeHtml(locationText || 'India') + '</div>'
            + '      <div class="small text-muted mb-2"><i class="bi bi-building me-1 text-secondary"></i>' + escapeHtml(center.address || '') + '</div>'
            + '      <p class="small text-muted flex-grow-1 mb-3">' + escapeHtml(shortDesc) + '</p>'
            + '      <div class="border-top pt-3 mt-auto">'
            + '        <div class="small mb-3"><i class="bi bi-telephone text-success me-1"></i><strong>Contact:</strong> ' + phoneDisplay + '</div>'
            + '        <div class="d-flex flex-wrap gap-2 justify-content-start align-items-center">'
            + '          <a href="' + detailHref + '" class="btn btn-outline-primary btn-sm rounded-pill px-3 fw-semibold">'
            + '            <i class="bi bi-info-circle me-1"></i>View More'
            + '          </a>'
            + '        </div>'
            + '      </div>'
            + '    </div>'
            + '  </div>'
            + '</div>';
    }

    global.ROLocations = {
        TAMIL_NADU_DISTRICTS: TAMIL_NADU_DISTRICTS,
        INDIA_STATES: ALL_STATES,
        getDistrictsForState: getDistrictsForState,
        populateStateSelect: populateStateSelect,
        populateDistrictSelect: populateDistrictSelect,
        initStateDistrictDropdowns: initStateDistrictDropdowns,
        escapeHtml: escapeHtml,
        resolveAssetUrl: resolveAssetUrl,
        resolvePageUrl: resolvePageUrl,
        getMatchBadgeHtml: getMatchBadgeHtml,
        renderCenterCard: renderCenterCard
    };
})(window);
