<?php

return [

    /*
    |--------------------------------------------------------------------------
    | Third Party Services
    |--------------------------------------------------------------------------
    |
    | This file is for storing the credentials for third party services such
    | as Mailgun, Postmark, AWS and more. This file provides the de facto
    | location for this type of information, allowing packages to have
    | a conventional file to locate the various service credentials.
    |
    */

    'postmark' => [
        'token' => env('POSTMARK_API_KEY'),
    ],

    'ses' => [
        'key' => env('AWS_ACCESS_KEY_ID'),
        'secret' => env('AWS_SECRET_ACCESS_KEY'),
        'region' => env('AWS_DEFAULT_REGION', 'us-east-1'),
    ],

    'resend' => [
        'key' => env('RESEND_API_KEY'),
    ],

    'slack' => [
        'notifications' => [
            'bot_user_oauth_token' => env('SLACK_BOT_USER_OAUTH_TOKEN'),
            'channel' => env('SLACK_BOT_USER_DEFAULT_CHANNEL'),
        ],
    ],

    'steam' => [
        'client_id' => null,
        'client_secret' => env('STEAM_KEY'),
        'redirect' => '/user/login/callback',
    ],

    'microsoft' => [
        'client_id' => env('MICROSOFT_CLIENT_ID'),
        'client_secret' => env('MICROSOFT_CLIENT_SECRET'),
        'redirect' => '/user/login/callback',
    ],

    'epicgames' => [
        'client_id' => env('EPIC_CLIENT_ID'),
        'client_secret' => env('EPIC_CLIENT_SECRET'),
        'redirect' => '/user/login/callback',
    ],

    'whatsapp' => [
        'admins' => [
            [
                'name' => env('WHATSAPP_ADMIN_1_NAME', 'Rifqi'),
                'number' => env('WHATSAPP_ADMIN_1_NUMBER', '6281212994597'),
                'role' => 'Founder',
            ],
            [
                'name' => env('WHATSAPP_ADMIN_2_NAME', 'Friell'),
                'number' => env('WHATSAPP_ADMIN_2_NUMBER', '6285883161047'),
                'role' => 'Founder',
            ],
        ],
    ],

    /*
    |--------------------------------------------------------------------------
    | QRIS Auto-Payment Gateway Scaffold (Deferred — Disabled by Default)
    |--------------------------------------------------------------------------
    | Ready to activate once a merchant account (Midtrans / Tripay / Pakasir)
    | is registered. Keep QRIS_ENABLED=false while WhatsApp Order Routing is
    | the active live checkout flow.
    */
    'qris' => [
        'enabled' => (bool) env('QRIS_ENABLED', false),
        'provider' => env('QRIS_PROVIDER', 'midtrans'), // midtrans | tripay | pakasir
        'sandbox' => (bool) env('QRIS_SANDBOX', true),
        'midtrans' => [
            'merchant_id' => env('MIDTRANS_MERCHANT_ID'),
            'client_key' => env('MIDTRANS_CLIENT_KEY'),
            'server_key' => env('MIDTRANS_SERVER_KEY'),
        ],
        'tripay' => [
            'merchant_code' => env('TRIPAY_MERCHANT_CODE'),
            'api_key' => env('TRIPAY_API_KEY'),
            'private_key' => env('TRIPAY_PRIVATE_KEY'),
        ],
        'pakasir' => [
            'project_slug' => env('PAKASIR_PROJECT_SLUG'),
            'api_key' => env('PAKASIR_API_KEY'),
        ],
    ],

];
