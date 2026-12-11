<?php

use Illuminate\Support\Facades\Schedule;

Schedule::command('rotasegura:expirar-planos')
    ->dailyAt('03:00')
    ->withoutOverlapping();
